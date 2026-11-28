package com.fitset.core.user.infra;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fitset.global.infra.slack.SlackProperties;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

@DisplayName("슬랙 가입 알림")
class SlackSignupNotifierTest {

    private static final String WEBHOOK_URL = "https://hooks.slack.test/services/T/B/S";

    @Nested
    @DisplayName("가입을 알릴 때")
    class Notify {

        @Test
        @DisplayName("가입 웹훅으로 닉네임을 담아 보낸다")
        void sendsNickname() {
            // given
            RestClient.Builder builder = RestClient.builder();
            MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
            server.expect(requestTo(WEBHOOK_URL))
                    .andExpect(method(HttpMethod.POST))
                    .andExpect(content()
                            .string(Matchers.allOf(Matchers.containsString("신규 가입"), Matchers.containsString("헬린이"))))
                    .andRespond(withSuccess());
            SlackSignupNotifier notifier = new SlackSignupNotifier(
                    new SlackProperties(null, null, WEBHOOK_URL), builder.build(), new SyncTaskExecutor());

            // when
            notifier.notify("헬린이");

            // then
            server.verify();
        }

        @Test
        @DisplayName("웹훅이 설정되지 않으면 보내지 않는다")
        void skipsWithoutWebhook() {
            // given
            RestClient.Builder builder = RestClient.builder();
            MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
            SlackSignupNotifier notifier = new SlackSignupNotifier(
                    new SlackProperties(null, null, ""), builder.build(), new SyncTaskExecutor());

            // when
            notifier.notify("헬린이");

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
            SlackSignupNotifier notifier = new SlackSignupNotifier(
                    new SlackProperties(null, null, WEBHOOK_URL), builder.build(), new SyncTaskExecutor());

            // when
            notifier.notify("헬린이");

            // then
            server.verify();
        }
    }
}
