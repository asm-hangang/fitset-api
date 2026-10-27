package com.fitset.admin.report.usecase;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.report.Report;
import com.fitset.core.domain.report.ReportStatus;
import com.fitset.core.domain.report.repository.ReportRepository;
import com.fitset.core.domain.social.repository.FeedCommentRepository;
import com.fitset.core.domain.social.repository.FeedRepository;
import com.fitset.core.domain.social.service.FeedService;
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
    private final FeedService feedService;

    public record Input(
            UUID reportId,
            ReportStatus status
    ) {
    }

    public void execute(Input input) {
        Report report = reportRepository.findById(input.reportId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.REPORT_NOT_FOUND));
        report.verifyReceived();

        reportRepository.findAllByTargetTypeAndTargetIdAndStatus(
                        report.getTargetType(), report.getTargetId(), ReportStatus.RECEIVED)
                .forEach(sameTargetReport -> sameTargetReport.handle(input.status()));
        if (input.status() != ReportStatus.RESOLVED) {
            return;
        }

        switch (report.getTargetType()) {
            case FEED -> feedRepository.findById(report.getTargetId()).ifPresent(feedService::deleteFeed);
            case COMMENT -> feedCommentRepository.findById(report.getTargetId()).ifPresent(feedService::deleteComment);
            case USER -> {
            }
        }
    }
}
