package com.fitset.api.report.usecase;

import com.fitset.api.report.client.SlackReportNotifier;
import com.fitset.core.domain.report.Report;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class NotifyReportCreatedUseCase {

    private final SlackReportNotifier slackReportNotifier;

    @TransactionalEventListener
    public void execute(Report report) {
        slackReportNotifier.notify(report);
    }
}
