package com.fitset.global.infra.slack;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fitset.global.error.ServerErrorCode;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

@DisplayName("슬랙 오류 알림")
class SlackErrorNotifierTest {

    private static final String WEBHOOK_URL = "https://hooks.slack.test/services/T/B/X";

    @Nested
    @DisplayName("서버 오류를 알릴 때")
    class Notify {

        @Test
        @DisplayName("에러 코드와 요청 경로와 예외를 웹훅으로 보낸다")
        void sendsErrorCodePathAndException() {
            // given
            RestClient.Builder builder = RestClient.builder();
            MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
            server.expect(requestTo(WEBHOOK_URL))
                    .andExpect(method(HttpMethod.POST))
                    .andExpect(content()
                            .string(Matchers.allOf(
                                    Matchers.containsString("INTERNAL_ERROR"),
                                    Matchers.containsString("POST /api/v1/workouts"),
                                    Matchers.containsString("java.lang.IllegalStateException: boom"))))
                    .andRespond(withSuccess());
            SlackErrorNotifier notifier = new SlackErrorNotifier(
                    new SlackProperties(WEBHOOK_URL, null, null), builder.build(), new SyncTaskExecutor());

            // when
            notifier.notify(
                    ServerErrorCode.INTERNAL_ERROR,
                    new IllegalStateException("boom"),
                    new MockHttpServletRequest("POST", "/api/v1/workouts"));

            // then
            server.verify();
        }

        @Test
        @DisplayName("웹훅이 설정되지 않으면 보내지 않는다")
        void skipsWithoutWebhook() {
            // given
            RestClient.Builder builder = RestClient.builder();
            MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
            SlackErrorNotifier notifier = new SlackErrorNotifier(
                    new SlackProperties("", null, null), builder.build(), new SyncTaskExecutor());

            // when
            notifier.notify(
                    ServerErrorCode.INTERNAL_ERROR,
                    new IllegalStateException("boom"),
                    new MockHttpServletRequest("GET", "/api/v1/workouts"));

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
            SlackErrorNotifier notifier = new SlackErrorNotifier(
                    new SlackProperties(WEBHOOK_URL, null, null), builder.build(), new SyncTaskExecutor());

            // when
            notifier.notify(
                    ServerErrorCode.INTERNAL_ERROR,
                    new IllegalStateException("boom"),
                    new MockHttpServletRequest("GET", "/api/v1/workouts"));

            // then
            server.verify();
        }
    }
}
