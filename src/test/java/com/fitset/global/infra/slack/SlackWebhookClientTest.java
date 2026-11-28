package com.fitset.global.infra.slack;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

@DisplayName("슬랙 웹훅 클라이언트")
class SlackWebhookClientTest {

    private static final String WEBHOOK_URL = "https://hooks.slack.test/services/T/B/X";

    @Nested
    @DisplayName("웹훅으로 보낼 때")
    class Send {

        @Test
        @DisplayName("문구를 text 필드에 담아 웹훅으로 보낸다")
        void postsTextToWebhook() {
            // given
            RestClient.Builder builder = RestClient.builder();
            MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
            server.expect(requestTo(WEBHOOK_URL))
                    .andExpect(method(HttpMethod.POST))
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(content().json("{\"text\":\"알림\"}"))
                    .andRespond(withSuccess());
            SlackWebhookClient client = new SlackWebhookClient(builder.build(), new SyncTaskExecutor());

            // when
            client.send(WEBHOOK_URL, "알림");

            // then
            server.verify();
        }

        @Test
        @DisplayName("웹훅이 설정되지 않으면 보내지 않는다")
        void skipsWithoutWebhook() {
            // given
            RestClient.Builder builder = RestClient.builder();
            MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
            SlackWebhookClient client = new SlackWebhookClient(builder.build(), new SyncTaskExecutor());

            // when
            client.send("", "알림");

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
            SlackWebhookClient client = new SlackWebhookClient(builder.build(), new SyncTaskExecutor());

            // when
            client.send(WEBHOOK_URL, "알림");

            // then
            server.verify();
        }
    }
}
