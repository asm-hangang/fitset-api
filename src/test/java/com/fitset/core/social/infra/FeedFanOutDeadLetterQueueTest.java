package com.fitset.core.social.infra;

import static java.util.concurrent.CompletableFuture.completedFuture;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.sqs.SqsAsyncClient;
import software.amazon.awssdk.services.sqs.model.ChangeMessageVisibilityBatchRequest;
import software.amazon.awssdk.services.sqs.model.ChangeMessageVisibilityBatchResponse;
import software.amazon.awssdk.services.sqs.model.GetQueueAttributesRequest;
import software.amazon.awssdk.services.sqs.model.GetQueueAttributesResponse;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.MessageSystemAttributeName;
import software.amazon.awssdk.services.sqs.model.QueueAttributeName;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageResponse;
import software.amazon.awssdk.services.sqs.model.StartMessageMoveTaskRequest;
import software.amazon.awssdk.services.sqs.model.StartMessageMoveTaskResponse;

@DisplayName("피드 fan-out DLQ")
class FeedFanOutDeadLetterQueueTest {

    private static final String DLQ_URL = "https://sqs.test/000000000000/feed-fan-out-dlq";
    private static final String DLQ_ARN = "arn:aws:sqs:ap-northeast-2:000000000000:feed-fan-out-dlq";

    private final SqsAsyncClient sqsAsyncClient = mock(SqsAsyncClient.class);
    private final FeedFanOutDeadLetterQueue queue = new FeedFanOutDeadLetterQueue(
            sqsAsyncClient, new FeedFanOutQueueProperties("https://sqs.test/000000000000/feed-fan-out", DLQ_URL));
    private final FeedFanOutDeadLetterQueue disabledQueue =
            new FeedFanOutDeadLetterQueue(sqsAsyncClient, new FeedFanOutQueueProperties(null, ""));

    private static Message message(String messageId, String feedId) {
        return Message.builder()
                .messageId(messageId)
                .receiptHandle("handle-" + messageId)
                .body(feedId)
                .attributes(Map.of(MessageSystemAttributeName.SENT_TIMESTAMP, "1793527200000"))
                .build();
    }

    private static ReceiveMessageResponse received(Message... messages) {
        return ReceiveMessageResponse.builder().messages(messages).build();
    }

    private void givenAttributes(Map<QueueAttributeName, String> attributes) {
        given(sqsAsyncClient.getQueueAttributes(any(GetQueueAttributesRequest.class)))
                .willReturn(completedFuture(GetQueueAttributesResponse.builder()
                        .attributes(attributes)
                        .build()));
    }

    @Nested
    @DisplayName("건수를 셀 때")
    class Count {

        @Test
        @DisplayName("보이는 메시지와 잠시 가려진 메시지를 더한다")
        void sumsVisibleAndNotVisible() {
            givenAttributes(Map.of(
                    QueueAttributeName.APPROXIMATE_NUMBER_OF_MESSAGES, "3",
                    QueueAttributeName.APPROXIMATE_NUMBER_OF_MESSAGES_NOT_VISIBLE, "2"));

            assertThat(queue.count()).isEqualTo(5);
        }

        @Test
        @DisplayName("DLQ 주소가 없으면 큐를 읽지 않고 0 을 돌려준다")
        void zeroWhenDisabled() {
            assertThat(disabledQueue.count()).isZero();
            verifyNoInteractions(sqsAsyncClient);
        }
    }

    @Nested
    @DisplayName("메시지를 들여다볼 때")
    class Peek {

        @Test
        @DisplayName("빈 응답이 올 때까지 읽어 모으고, 읽은 메시지는 바로 다시 보이게 되돌린다")
        void readsUntilEmptyAndReleases() {
            given(sqsAsyncClient.receiveMessage(any(ReceiveMessageRequest.class)))
                    .willReturn(completedFuture(received(message("m1", "feed-1"), message("m2", "feed-2"))))
                    .willReturn(completedFuture(received(message("m3", "feed-3"))))
                    .willReturn(completedFuture(received()));
            given(sqsAsyncClient.changeMessageVisibilityBatch(any(ChangeMessageVisibilityBatchRequest.class)))
                    .willReturn(completedFuture(
                            ChangeMessageVisibilityBatchResponse.builder().build()));

            List<FeedFanOutDeadLetter> deadLetters = queue.peek();

            assertThat(deadLetters)
                    .containsExactly(
                            new FeedFanOutDeadLetter("m1", "feed-1", Instant.ofEpochMilli(1793527200000L)),
                            new FeedFanOutDeadLetter("m2", "feed-2", Instant.ofEpochMilli(1793527200000L)),
                            new FeedFanOutDeadLetter("m3", "feed-3", Instant.ofEpochMilli(1793527200000L)));
            ArgumentCaptor<ChangeMessageVisibilityBatchRequest> released =
                    ArgumentCaptor.forClass(ChangeMessageVisibilityBatchRequest.class);
            verify(sqsAsyncClient, times(2)).changeMessageVisibilityBatch(released.capture());
            assertThat(released.getAllValues())
                    .flatExtracting(ChangeMessageVisibilityBatchRequest::entries)
                    .extracting("receiptHandle", "visibilityTimeout")
                    .containsExactly(tuple("handle-m1", 0), tuple("handle-m2", 0), tuple("handle-m3", 0));
        }

        @Test
        @DisplayName("같은 메시지가 다시 읽히면 한 번만 담는다")
        void keepsDuplicateOnce() {
            given(sqsAsyncClient.receiveMessage(any(ReceiveMessageRequest.class)))
                    .willReturn(completedFuture(received(message("m1", "feed-1"))))
                    .willReturn(completedFuture(received(message("m1", "feed-1"))))
                    .willReturn(completedFuture(received()));
            given(sqsAsyncClient.changeMessageVisibilityBatch(any(ChangeMessageVisibilityBatchRequest.class)))
                    .willReturn(completedFuture(
                            ChangeMessageVisibilityBatchResponse.builder().build()));

            assertThat(queue.peek()).hasSize(1);
        }

        @Test
        @DisplayName("DLQ 주소가 없으면 큐를 읽지 않고 빈 목록을 돌려준다")
        void emptyWhenDisabled() {
            assertThat(disabledQueue.peek()).isEmpty();
            verifyNoInteractions(sqsAsyncClient);
        }
    }

    @Nested
    @DisplayName("재처리할 때")
    class Redrive {

        @Test
        @DisplayName("DLQ 의 메시지를 원래 큐로 옮기는 작업을 시작한다")
        void startsMessageMoveTaskFromDeadLetterQueue() {
            givenAttributes(Map.of(QueueAttributeName.QUEUE_ARN, DLQ_ARN));
            given(sqsAsyncClient.startMessageMoveTask(any(StartMessageMoveTaskRequest.class)))
                    .willReturn(completedFuture(
                            StartMessageMoveTaskResponse.builder().build()));

            queue.redrive();

            verify(sqsAsyncClient)
                    .startMessageMoveTask(StartMessageMoveTaskRequest.builder()
                            .sourceArn(DLQ_ARN)
                            .build());
        }

        @Test
        @DisplayName("DLQ 주소가 없으면 아무것도 하지 않는다")
        void nothingWhenDisabled() {
            disabledQueue.redrive();

            verifyNoInteractions(sqsAsyncClient);
        }
    }
}
