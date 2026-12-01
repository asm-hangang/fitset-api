package com.fitset.core.social.infra;

import static java.util.Objects.requireNonNull;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.sqs.SqsAsyncClient;
import software.amazon.awssdk.services.sqs.model.ChangeMessageVisibilityBatchRequest;
import software.amazon.awssdk.services.sqs.model.ChangeMessageVisibilityBatchRequestEntry;
import software.amazon.awssdk.services.sqs.model.GetQueueAttributesRequest;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.MessageSystemAttributeName;
import software.amazon.awssdk.services.sqs.model.QueueAttributeName;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;
import software.amazon.awssdk.services.sqs.model.StartMessageMoveTaskRequest;

@RequiredArgsConstructor
public class FeedFanOutDeadLetterQueue {

    private static final int MAX_RECEIVE_CALLS = 10;
    private static final int BATCH_SIZE = 10;
    private static final int PEEK_VISIBILITY_SECONDS = 10;
    private static final int WAIT_SECONDS = 1;

    private final SqsAsyncClient sqsAsyncClient;
    private final FeedFanOutQueueProperties properties;

    public long count() {
        if (!isEnabled()) {
            return 0;
        }
        Map<QueueAttributeName, String> attributes = attributesOf(
                QueueAttributeName.APPROXIMATE_NUMBER_OF_MESSAGES,
                QueueAttributeName.APPROXIMATE_NUMBER_OF_MESSAGES_NOT_VISIBLE);

        return attributes.values().stream().mapToLong(Long::parseLong).sum();
    }

    public List<FeedFanOutDeadLetter> peek() {
        if (!isEnabled()) {
            return List.of();
        }
        List<List<Message>> batches = new ArrayList<>();
        for (int call = 0; call < MAX_RECEIVE_CALLS; call++) {
            List<Message> received = receive();
            if (received.isEmpty()) {
                break;
            }
            batches.add(received);
        }
        batches.forEach(this::release);

        Map<String, Message> messageById = new LinkedHashMap<>();
        batches.forEach(batch -> batch.forEach(message -> messageById.put(message.messageId(), message)));
        return messageById.values().stream()
                .map(FeedFanOutDeadLetterQueue::toDeadLetter)
                .toList();
    }

    public void redrive() {
        if (!isEnabled()) {
            return;
        }
        String queueArn =
                requireNonNull(attributesOf(QueueAttributeName.QUEUE_ARN).get(QueueAttributeName.QUEUE_ARN));

        sqsAsyncClient
                .startMessageMoveTask(StartMessageMoveTaskRequest.builder()
                        .sourceArn(queueArn)
                        .build())
                .join();
    }

    private boolean isEnabled() {
        String queueUrl = properties.deadLetterQueueUrl();
        return queueUrl != null && !queueUrl.isBlank();
    }

    private Map<QueueAttributeName, String> attributesOf(QueueAttributeName... names) {
        return sqsAsyncClient
                .getQueueAttributes(GetQueueAttributesRequest.builder()
                        .queueUrl(properties.deadLetterQueueUrl())
                        .attributeNames(names)
                        .build())
                .join()
                .attributes();
    }

    private List<Message> receive() {
        return sqsAsyncClient
                .receiveMessage(ReceiveMessageRequest.builder()
                        .queueUrl(properties.deadLetterQueueUrl())
                        .maxNumberOfMessages(BATCH_SIZE)
                        .visibilityTimeout(PEEK_VISIBILITY_SECONDS)
                        .waitTimeSeconds(WAIT_SECONDS)
                        .messageSystemAttributeNames(MessageSystemAttributeName.SENT_TIMESTAMP)
                        .build())
                .join()
                .messages();
    }

    private void release(List<Message> messages) {
        List<ChangeMessageVisibilityBatchRequestEntry> entries = new ArrayList<>();
        for (Message message : messages) {
            entries.add(ChangeMessageVisibilityBatchRequestEntry.builder()
                    .id(String.valueOf(entries.size()))
                    .receiptHandle(message.receiptHandle())
                    .visibilityTimeout(0)
                    .build());
        }

        sqsAsyncClient
                .changeMessageVisibilityBatch(ChangeMessageVisibilityBatchRequest.builder()
                        .queueUrl(properties.deadLetterQueueUrl())
                        .entries(entries)
                        .build())
                .join();
    }

    private static FeedFanOutDeadLetter toDeadLetter(Message message) {
        String sentTimestamp = requireNonNull(message.attributes().get(MessageSystemAttributeName.SENT_TIMESTAMP));

        return new FeedFanOutDeadLetter(
                message.messageId(), message.body(), Instant.ofEpochMilli(Long.parseLong(sentTimestamp)));
    }
}
