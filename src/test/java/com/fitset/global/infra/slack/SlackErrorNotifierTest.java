package com.fitset.global.infra.slack;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import com.fitset.global.exception.code.ServerErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;

@ExtendWith(MockitoExtension.class)
@DisplayName("슬랙 오류 알림")
class SlackErrorNotifierTest {

    private static final String WEBHOOK_URL = "https://hooks.slack.test/services/T/B/X";

    @Mock
    SlackWebhookClient slackWebhookClient;

    SlackErrorNotifier notifier;

    @BeforeEach
    void setUp() {
        notifier = new SlackErrorNotifier(new SlackProperties(WEBHOOK_URL, "", ""), slackWebhookClient);
    }

    @Nested
    @DisplayName("서버 오류를 알릴 때")
    class Notify {

        @Test
        @DisplayName("에러 코드와 요청 경로와 예외를 오류 웹훅으로 보낸다")
        void sendsErrorCodePathAndException() {
            // when
            notifier.notify(
                    ServerErrorCode.INTERNAL_ERROR,
                    new IllegalStateException("boom"),
                    new MockHttpServletRequest("POST", "/api/v1/workouts"));

            // then
            ArgumentCaptor<String> text = ArgumentCaptor.forClass(String.class);
            verify(slackWebhookClient).send(eq(WEBHOOK_URL), text.capture());
            assertThat(text.getValue())
                    .contains("INTERNAL_ERROR", "POST /api/v1/workouts", "java.lang.IllegalStateException: boom");
        }
    }
}
