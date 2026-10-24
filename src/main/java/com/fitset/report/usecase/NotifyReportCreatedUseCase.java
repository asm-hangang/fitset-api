package com.fitset.report.usecase;

import com.fitset.report.client.SlackReportNotifier;
import com.fitset.report.domain.Report;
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
