package com.fitset.listener;

import com.fitset.domain.report.ReportCreatedEvent;
import com.fitset.domain.report.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class ReportEventListener {

    private final ReportService reportService;

    @TransactionalEventListener
    public void notifyReportCreated(ReportCreatedEvent event) {
        reportService.notifyReportCreated(event.report());
    }
}
