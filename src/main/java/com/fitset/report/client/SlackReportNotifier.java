package com.fitset.report.client;

import com.fitset._common.notifier.SlackProperties;
import com.fitset.report.domain.Report;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Slf4j
@Component
public class SlackReportNotifier {

    private final String webhookUrl;
    private final RestClient restClient;
    private final TaskExecutor taskExecutor;

    public SlackReportNotifier(
            SlackProperties properties,
            @Qualifier("slackRestClient") RestClient restClient,
            @Qualifier("applicationTaskExecutor") TaskExecutor taskExecutor
    ) {
        this.webhookUrl = properties.reportWebhookUrl();
        this.restClient = restClient;
        this.taskExecutor = taskExecutor;
    }

    public void notify(Report report) {
        if (StringUtils.isBlank(webhookUrl)) {
            return;
        }
        String text = """
                :rotating_light: *신고 접수* `%s` %s
                대상: `%s`
                신고 ID: `%s` — 내용은 관리자 웹에서 확인""".formatted(
                report.getTargetType(), report.getReason(), report.getTargetId(), report.getId());
        taskExecutor.execute(() -> {
            try {
                restClient.post()
                        .uri(webhookUrl)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of("text", text))
                        .retrieve()
                        .toBodilessEntity();
            } catch (RestClientException ex) {
                log.warn("슬랙 신고 알림 전송 실패: {}", ex.getMessage());
            }
        });
    }
}
