package com.fitset._common.notifier;

import com.fitset._common.exception.errorcode.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Slf4j
@Component
public class SlackErrorNotifier {

    private static final String TRACE_ID_KEY = "dd.trace_id";

    private final String webhookUrl;
    private final RestClient restClient;
    private final TaskExecutor taskExecutor;

    public SlackErrorNotifier(
            SlackProperties properties,
            @Qualifier("slackRestClient") RestClient restClient,
            @Qualifier("applicationTaskExecutor") TaskExecutor taskExecutor
    ) {
        this.webhookUrl = properties.errorWebhookUrl();
        this.restClient = restClient;
        this.taskExecutor = taskExecutor;
    }

    public void notify(ErrorCode code, Exception e, HttpServletRequest request) {
        if (StringUtils.isBlank(webhookUrl)) {
            return;
        }
        String text = ":rotating_light: *%s* `%s %s`\n```%s```\ntrace_id: %s".formatted(
                code.name(), request.getMethod(), request.getRequestURI(), e, MDC.get(TRACE_ID_KEY));
        taskExecutor.execute(() -> {
            try {
                restClient.post()
                        .uri(webhookUrl)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of("text", text))
                        .retrieve()
                        .toBodilessEntity();
            } catch (RestClientException ex) {
                log.warn("슬랙 에러 알림 전송 실패: {}", ex.getMessage());
            }
        });
    }
}
