package com.fitset.core.report.listener;

import com.fitset.core.report.event.ReportCreatedEvent;
import com.fitset.core.report.service.ReportService;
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
