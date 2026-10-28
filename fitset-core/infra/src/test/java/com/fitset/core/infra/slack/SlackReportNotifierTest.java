package com.fitset.core.infra.slack;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fitset.core.domain.report.Report;
import com.fitset.core.domain.report.ReportReason;
import com.fitset.core.domain.report.ReportTargetType;
import java.util.UUID;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class SlackReportNotifierTest {

    private static final String WEBHOOK_URL = "https://hooks.slack.test/services/T/B/R";

    private static Report commentReport() {
        return new Report(UUID.randomUUID(), ReportTargetType.COMMENT, UUID.randomUUID(), UUID.randomUUID(),
                "헬린이", null, "광고 링크 도배", ReportReason.OTHER, "같은 댓글을 여러 피드에 남김");
    }

    @Nested
    class 신고가_들어오면_운영자_슬랙으로_알린다 {

        @Test
        void 대상_종류와_사유와_신고_ID만_보내고_대상_id와_닉네임과_본문은_싣지_않는다() {
            // given
            Report report = commentReport();
            RestClient.Builder builder = RestClient.builder();
            MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
            server.expect(requestTo(WEBHOOK_URL))
                    .andExpect(method(HttpMethod.POST))
                    .andExpect(content().string(Matchers.allOf(
                            Matchers.containsString("COMMENT"),
                            Matchers.containsString("OTHER"),
                            Matchers.not(Matchers.containsString(report.getTargetId().toString())),
                            Matchers.not(Matchers.containsString(report.getTargetUserId().toString())),
                            Matchers.not(Matchers.containsString("헬린이")),
                            Matchers.not(Matchers.containsString("광고 링크 도배")),
                            Matchers.not(Matchers.containsString("같은 댓글을 여러 피드에 남김")))))
                    .andRespond(withSuccess());
            SlackReportNotifier notifier = new SlackReportNotifier(
                    new SlackProperties(null, WEBHOOK_URL), builder.build(), new SyncTaskExecutor());

            // when
            notifier.notify(report);

            // then
            server.verify();
        }

        @Test
        void 웹훅이_설정되지_않으면_보내지_않는다() {
            // given
            RestClient.Builder builder = RestClient.builder();
            MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
            SlackReportNotifier notifier = new SlackReportNotifier(
                    new SlackProperties(null, ""), builder.build(), new SyncTaskExecutor());

            // when
            notifier.notify(commentReport());

            // then
            server.verify();
        }

        @Test
        void 슬랙이_실패해도_예외를_밖으로_던지지_않는다() {
            // given
            RestClient.Builder builder = RestClient.builder();
            MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
            server.expect(requestTo(WEBHOOK_URL)).andRespond(withServerError());
            SlackReportNotifier notifier = new SlackReportNotifier(
                    new SlackProperties(null, WEBHOOK_URL), builder.build(), new SyncTaskExecutor());

            // when
            notifier.notify(commentReport());

            // then
            server.verify();
        }
    }
}
