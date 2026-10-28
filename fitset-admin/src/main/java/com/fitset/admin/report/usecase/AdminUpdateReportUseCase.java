package com.fitset.admin.report.usecase;

import com.fitset.admin.social.service.FeedDeletionService;
import com.fitset.core.domain.report.Report;
import com.fitset.core.domain.report.ReportStatus;
import com.fitset.core.domain.report.repository.ReportRepository;
import com.fitset.core.domain.social.repository.FeedCommentRepository;
import com.fitset.core.domain.social.repository.FeedRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class AdminUpdateReportUseCase {

    private final ReportRepository reportRepository;
    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedDeletionService feedDeletionService;

    public record Input(
            UUID reportId,
            ReportStatus status
    ) {
    }

    public void execute(Input input) {
        Report report = reportRepository.getById(input.reportId());
        report.verifyReceived();

        reportRepository.findAllByTargetTypeAndTargetIdAndStatus(
                        report.getTargetType(), report.getTargetId(), ReportStatus.RECEIVED)
                .forEach(sameTargetReport -> sameTargetReport.handle(input.status()));
        if (input.status() != ReportStatus.RESOLVED) {
            return;
        }

        switch (report.getTargetType()) {
            case FEED -> feedRepository.findById(report.getTargetId()).ifPresent(feedDeletionService::deleteFeed);
            case COMMENT -> feedCommentRepository.findById(report.getTargetId()).ifPresent(feedDeletionService::deleteComment);
            case USER -> {
            }
        }
    }
}
