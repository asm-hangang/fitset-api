package com.fitset.global.infra.slack;

import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Slf4j
public class SlackWebhookClient {

    private final RestClient restClient;
    private final TaskExecutor taskExecutor;

    public SlackWebhookClient(
            @Qualifier("slackRestClient") RestClient restClient,
            @Qualifier("applicationTaskExecutor") TaskExecutor taskExecutor) {
        this.restClient = restClient;
        this.taskExecutor = taskExecutor;
    }

    public void send(String webhookUrl, String text) {
        if (StringUtils.isBlank(webhookUrl)) {
            return;
        }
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
                log.warn("슬랙 알림 전송 실패: {}", ex.getMessage());
            }
        });
    }
}
