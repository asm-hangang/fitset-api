package com.fitset.core.report.infra;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fitset.core.report.domain.Report;
import com.fitset.core.report.domain.ReportReason;
import com.fitset.core.report.domain.ReportTargetType;
import com.fitset.global.infra.slack.SlackProperties;
import java.util.UUID;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

@DisplayName("슬랙 신고 알림")
class SlackReportNotifierTest {

    private static final String WEBHOOK_URL = "https://hooks.slack.test/services/T/B/R";

    private static Report commentReport() {
        return new Report(
                UUID.randomUUID(),
                ReportTargetType.COMMENT,
                UUID.randomUUID(),
                UUID.randomUUID(),
                "헬린이",
                null,
                "광고 링크 도배",
                ReportReason.OTHER,
                "같은 댓글을 여러 피드에 남김");
    }

    @Nested
    @DisplayName("신고를 알릴 때")
    class Notify {

        @Test
        @DisplayName("대상 종류와 사유와 신고 ID 만 보내고 대상 id 와 닉네임과 본문은 싣지 않는다")
        void sendsOnlyTargetTypeReasonAndReportId() {
            // given
            Report report = commentReport();
            RestClient.Builder builder = RestClient.builder();
            MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
            server.expect(requestTo(WEBHOOK_URL))
                    .andExpect(method(HttpMethod.POST))
                    .andExpect(content()
                            .string(Matchers.allOf(
                                    Matchers.containsString("COMMENT"),
                                    Matchers.containsString("OTHER"),
                                    Matchers.not(Matchers.containsString(
                                            report.getTargetId().toString())),
                                    Matchers.not(Matchers.containsString(
                                            report.getTargetUserId().toString())),
                                    Matchers.not(Matchers.containsString("헬린이")),
                                    Matchers.not(Matchers.containsString("광고 링크 도배")),
                                    Matchers.not(Matchers.containsString("같은 댓글을 여러 피드에 남김")))))
                    .andRespond(withSuccess());
            SlackReportNotifier notifier = new SlackReportNotifier(
                    new SlackProperties(null, WEBHOOK_URL, null), builder.build(), new SyncTaskExecutor());

            // when
            notifier.notify(report);

            // then
            server.verify();
        }

        @Test
        @DisplayName("웹훅이 설정되지 않으면 보내지 않는다")
        void skipsWithoutWebhook() {
            // given
            RestClient.Builder builder = RestClient.builder();
            MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
            SlackReportNotifier notifier = new SlackReportNotifier(
                    new SlackProperties(null, "", null), builder.build(), new SyncTaskExecutor());

            // when
            notifier.notify(commentReport());

            // then
            server.verify();
        }

        @Test
        @DisplayName("슬랙이 실패해도 예외를 밖으로 던지지 않는다")
        void doesNotThrowOnSlackFailure() {
            // given
            RestClient.Builder builder = RestClient.builder();
            MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
            server.expect(requestTo(WEBHOOK_URL)).andRespond(withServerError());
            SlackReportNotifier notifier = new SlackReportNotifier(
                    new SlackProperties(null, WEBHOOK_URL, null), builder.build(), new SyncTaskExecutor());

            // when
            notifier.notify(commentReport());

            // then
            server.verify();
        }
    }
}
