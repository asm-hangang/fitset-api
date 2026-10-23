package com.fitset.report.client;

import com.fitset._common.notifier.SlackProperties;
import com.fitset.report.domain.Report;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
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

    @TransactionalEventListener
    public void notify(Report report) {
        if (StringUtils.isBlank(webhookUrl)) {
            return;
        }
        String text = """
                :rotating_light: *신고 접수* `%s` %s
                대상: `%s` · 작성자: %s `%s`
                제목: %s
                내용: %s
                상세: %s
                신고 ID: `%s`""".formatted(
                report.getTargetType(), report.getReason(),
                report.getTargetId(), report.getTargetNickname(), report.getTargetUserId(),
                Objects.requireNonNullElse(report.getTargetTitle(), "-"),
                Objects.requireNonNullElse(report.getTargetContent(), "-"),
                Objects.requireNonNullElse(report.getDetail(), "-"),
                report.getId());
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
