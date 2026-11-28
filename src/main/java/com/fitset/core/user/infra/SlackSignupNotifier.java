package com.fitset.core.user.infra;

import com.fitset.global.infra.slack.SlackProperties;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Slf4j
public class SlackSignupNotifier {

    private final String webhookUrl;
    private final RestClient restClient;
    private final TaskExecutor taskExecutor;

    public SlackSignupNotifier(
            SlackProperties properties,
            @Qualifier("slackRestClient") RestClient restClient,
            @Qualifier("applicationTaskExecutor") TaskExecutor taskExecutor) {
        this.webhookUrl = properties.signupWebhookUrl();
        this.restClient = restClient;
        this.taskExecutor = taskExecutor;
    }

    public void notify(String nickname) {
        if (StringUtils.isBlank(webhookUrl)) {
            return;
        }
        String text = ":tada: *신규 가입* `%s`".formatted(nickname);
        taskExecutor.execute(() -> {
            try {
                restClient
                        .post()
                        .uri(webhookUrl)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of("text", text))
                        .retrieve()
                        .toBodilessEntity();
            } catch (RestClientException ex) {
                log.warn("슬랙 가입 알림 전송 실패: {}", ex.getMessage());
            }
        });
    }
}
