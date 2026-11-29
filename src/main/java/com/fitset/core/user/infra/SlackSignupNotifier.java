package com.fitset.core.user.infra;

import com.fitset.global.infra.slack.SlackProperties;
import com.fitset.global.infra.slack.SlackWebhookClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SlackSignupNotifier {

    private final SlackProperties properties;
    private final SlackWebhookClient slackWebhookClient;

    public void notify(String nickname) {
        slackWebhookClient.send(properties.signupWebhookUrl(), ":tada: *신규 가입* `%s`".formatted(nickname));
    }
}
