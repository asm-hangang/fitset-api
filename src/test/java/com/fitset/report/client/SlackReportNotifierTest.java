package com.fitset.report.client;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fitset._common.notifier.SlackProperties;
import com.fitset.fixture.report.ReportFixture;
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

    @Nested
    class 신고가_들어오면_운영자_슬랙으로_알린다 {

        @Test
        void 대상과_사유와_신고_순간의_내용을_웹훅으로_보낸다() {
            // given
            RestClient.Builder builder = RestClient.builder();
            MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
            server.expect(requestTo(WEBHOOK_URL))
                    .andExpect(method(HttpMethod.POST))
                    .andExpect(content().string(Matchers.allOf(
                            Matchers.containsString("COMMENT"),
                            Matchers.containsString("OTHER"),
                            Matchers.containsString("헬린이"),
                            Matchers.containsString("광고 링크 도배"),
                            Matchers.containsString("같은 댓글을 여러 피드에 남김"))))
                    .andRespond(withSuccess());
            SlackReportNotifier notifier = new SlackReportNotifier(
                    new SlackProperties(null, WEBHOOK_URL), builder.build(), new SyncTaskExecutor());

            // when
            notifier.notify(ReportFixture.commentReport(UUID.randomUUID(), UUID.randomUUID()));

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
            notifier.notify(ReportFixture.commentReport(UUID.randomUUID(), UUID.randomUUID()));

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
            notifier.notify(ReportFixture.commentReport(UUID.randomUUID(), UUID.randomUUID()));

            // then
            server.verify();
        }
    }
}
