package com.fitset.core.user.infra;

import static org.mockito.Mockito.verify;

import com.fitset.global.infra.slack.SlackProperties;
import com.fitset.global.infra.slack.SlackWebhookClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("슬랙 가입 알림")
class SlackSignupNotifierTest {

    private static final String WEBHOOK_URL = "https://hooks.slack.test/services/T/B/S";

    @Mock
    SlackWebhookClient slackWebhookClient;

    SlackSignupNotifier notifier;

    @BeforeEach
    void setUp() {
        notifier = new SlackSignupNotifier(new SlackProperties("", "", WEBHOOK_URL), slackWebhookClient);
    }

    @Nested
    @DisplayName("가입을 알릴 때")
    class Notify {

        @Test
        @DisplayName("가입 웹훅으로 닉네임을 담아 보낸다")
        void sendsNickname() {
            // when
            notifier.notify("헬린이");

            // then
            verify(slackWebhookClient).send(WEBHOOK_URL, ":tada: *신규 가입* `헬린이`");
        }
    }
}
