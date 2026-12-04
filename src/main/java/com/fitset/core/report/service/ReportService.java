package com.fitset.core.report.service;

import com.fitset.core.report.domain.Report;
import com.fitset.core.report.domain.ReportStatus;
import com.fitset.core.report.domain.ReportTargetType;
import com.fitset.core.report.event.ReportCreatedEvent;
import com.fitset.core.report.infra.SlackReportNotifier;
import com.fitset.core.report.repository.ReportRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final ReportRepository reportRepository;
    private final SlackReportNotifier slackReportNotifier;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public boolean exists(UUID reporterId, ReportTargetType targetType, UUID targetId) {
        return reportRepository.existsByReporterIdAndTargetTypeAndTargetId(reporterId, targetType, targetId);
    }

    @Transactional(readOnly = true)
    public long countByStatus(ReportStatus status) {
        return reportRepository.countByStatus(status);
    }

    @Transactional(readOnly = true)
    public long countByTargetUserId(UUID targetUserId) {
        return reportRepository.countByTargetUserId(targetUserId);
    }

    @Transactional
    public void save(Report report) {
        reportRepository.save(report);
        eventPublisher.publishEvent(new ReportCreatedEvent(report));
    }

    public void notifyReportCreated(Report report) {
        slackReportNotifier.notify(report);
    }
}
