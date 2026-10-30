package com.fitset.admin.report;

import com.fitset.admin.report.dto.ReportListResponse;
import com.fitset.admin.report.dto.UpdateReportRequest;
import com.fitset.admin.social.service.FeedDeletionService;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.report.Report;
import com.fitset.core.domain.report.ReportRepository;
import com.fitset.core.domain.report.ReportStatus;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminReportService {

    private final ReportRepository reportRepository;
    private final UserProfileRepository userProfileRepository;
    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedDeletionService feedDeletionService;

    @Transactional(readOnly = true)
    public ReportListResponse getReports(@Nullable ReportStatus status, int page, int limit) {
        Slice<Report> reports = reportRepository.findPageByStatus(status, getPageRequest(page, limit));
        List<UserProfile> reporterProfiles = userProfileRepository.findAllByUserIdIn(reporterIdsOf(reports));

        return ReportListResponse.of(reports, reporterProfiles);
    }

    @Transactional
    public void updateReport(UUID reportId, UpdateReportRequest request) {
        Report report = reportRepository.getById(reportId);
        report.verifyReceived();

        List<Report> sameTargetReports = reportRepository.findAllByTargetTypeAndTargetIdAndStatus(
                report.getTargetType(), report.getTargetId(), ReportStatus.RECEIVED);

        sameTargetReports.forEach(sameTargetReport -> sameTargetReport.handle(request.status()));
        if (request.status() == ReportStatus.RESOLVED) {
            deleteTargetOf(report);
        }
    }

    @Scheduled(cron = "0 0 4 * * *", zone = "Asia/Seoul")
    @Transactional
    public void purgeExpiredReports() {
        reportRepository.deleteAllByCreatedAtBefore(Report.expiredBefore(Instant.now()));
    }

    private static PageRequest getPageRequest(int page, int limit) {
        return PageQuery.of(page, limit).toPageRequest();
    }

    private List<UUID> reporterIdsOf(Slice<Report> reports) {
        return reports.getContent().stream().map(Report::getReporterId).toList();
    }

    private void deleteTargetOf(Report report) {
        switch (report.getTargetType()) {
            case FEED -> feedRepository.findById(report.getTargetId()).ifPresent(feedDeletionService::deleteFeed);
            case COMMENT -> feedCommentRepository.findById(report.getTargetId())
                    .ifPresent(feedDeletionService::deleteComment);
            case USER -> {
            }
        }
    }
}
