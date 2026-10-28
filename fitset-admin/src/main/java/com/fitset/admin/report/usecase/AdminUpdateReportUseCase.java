package com.fitset.admin.report.usecase;

import com.fitset.admin.social.service.FeedDeletionService;
import com.fitset.core.domain.report.Report;
import com.fitset.core.domain.report.ReportRepository;
import com.fitset.core.domain.report.ReportStatus;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.FeedRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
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

    @Transactional
    public void execute(Input input) {
        Report report = reportRepository.getById(input.reportId());
        report.verifyReceived();

        List<Report> sameTargetReports = reportRepository.findAllByTargetTypeAndTargetIdAndStatus(
                report.getTargetType(), report.getTargetId(), ReportStatus.RECEIVED);

        sameTargetReports.forEach(sameTargetReport -> sameTargetReport.handle(input.status()));
        if (input.status() == ReportStatus.RESOLVED) {
            deleteTargetOf(report);
        }
    }

    private void deleteTargetOf(Report report) {
        switch (report.getTargetType()) {
            case FEED -> feedRepository.findById(report.getTargetId()).ifPresent(feedDeletionService::deleteFeed);
            case COMMENT -> feedCommentRepository.findById(report.getTargetId()).ifPresent(feedDeletionService::deleteComment);
            case USER -> {
            }
        }
    }
}
