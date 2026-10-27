package com.fitset.core.infra.slack;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fitset.core.domain.common.exception.errorcode.ServerErrorCode;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class SlackErrorNotifierTest {

    private static final String WEBHOOK_URL = "https://hooks.slack.test/services/T/B/X";

    @Nested
    class 서버_오류를_슬랙으로_알린다 {

        @Test
        void 에러_코드와_요청_경로와_예외를_웹훅으로_보낸다() {
            // given
            RestClient.Builder builder = RestClient.builder();
            MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
            server.expect(requestTo(WEBHOOK_URL))
                    .andExpect(method(HttpMethod.POST))
                    .andExpect(content().string(Matchers.allOf(
                            Matchers.containsString("INTERNAL_ERROR"),
                            Matchers.containsString("POST /api/v1/workouts"),
                            Matchers.containsString("java.lang.IllegalStateException: boom"))))
                    .andRespond(withSuccess());
            SlackErrorNotifier notifier = new SlackErrorNotifier(
                    new SlackProperties(WEBHOOK_URL, null), builder.build(), new SyncTaskExecutor());

            // when
            notifier.notify(ServerErrorCode.INTERNAL_ERROR, new IllegalStateException("boom"),
                    new MockHttpServletRequest("POST", "/api/v1/workouts"));

            // then
            server.verify();
        }

        @Test
        void 웹훅이_설정되지_않으면_보내지_않는다() {
            // given
            RestClient.Builder builder = RestClient.builder();
            MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
            SlackErrorNotifier notifier = new SlackErrorNotifier(
                    new SlackProperties("", null), builder.build(), new SyncTaskExecutor());

            // when
            notifier.notify(ServerErrorCode.INTERNAL_ERROR, new IllegalStateException("boom"),
                    new MockHttpServletRequest("GET", "/api/v1/workouts"));

            // then
            server.verify();
        }

        @Test
        void 슬랙이_실패해도_예외를_밖으로_던지지_않는다() {
            // given
            RestClient.Builder builder = RestClient.builder();
            MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
            server.expect(requestTo(WEBHOOK_URL)).andRespond(withServerError());
            SlackErrorNotifier notifier = new SlackErrorNotifier(
                    new SlackProperties(WEBHOOK_URL, null), builder.build(), new SyncTaskExecutor());

            // when
            notifier.notify(ServerErrorCode.INTERNAL_ERROR, new IllegalStateException("boom"),
                    new MockHttpServletRequest("GET", "/api/v1/workouts"));

            // then
            server.verify();
        }
    }
}
