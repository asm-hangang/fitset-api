package com.fitset.core.report.infra;

import com.fitset.core.report.domain.Report;
import com.fitset.global.infra.slack.SlackProperties;
import com.fitset.global.infra.slack.SlackWebhookClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SlackReportNotifier {

    private final SlackProperties properties;
    private final SlackWebhookClient slackWebhookClient;

    public void notify(Report report) {
        String text =
                """
                :rotating_light: *신고 접수* `%s` %s
                신고 ID: `%s` — 대상·내용은 관리자 웹에서 확인"""
                        .formatted(report.getTargetType(), report.getReason(), report.getId());
        slackWebhookClient.send(properties.reportWebhookUrl(), text);
    }
}
