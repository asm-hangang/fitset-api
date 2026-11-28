package com.fitset.admin.report.service;

import com.fitset.admin.auth.domain.AdminAccount;
import com.fitset.admin.auth.repository.AdminAccountRepository;
import com.fitset.admin.report.dto.ReportListResponse;
import com.fitset.admin.report.dto.UpdateReportRequest;
import com.fitset.core.report.domain.Report;
import com.fitset.core.report.domain.ReportStatus;
import com.fitset.core.report.repository.ReportRepository;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.social.service.CommentRemover;
import com.fitset.core.social.service.FeedRemover;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.global.common.PageQuery;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminReportService {

    private final ReportRepository reportRepository;
    private final AdminAccountRepository adminAccountRepository;
    private final UserProfileRepository userProfileRepository;
    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedRemover feedRemover;
    private final CommentRemover commentRemover;

    @Transactional(readOnly = true)
    public ReportListResponse getReports(
            @Nullable ReportStatus status,
            @Nullable UUID targetUserId,
            PageQuery pageQuery
    ) {
        Slice<Report> reports =
                reportRepository.findPageByStatusAndTargetUserId(status, targetUserId, pageQuery.toPageRequest());

        List<UUID> reporterIds = reports.getContent().stream().map(Report::getReporterId).toList();
        List<UserProfile> reporterProfiles = userProfileRepository.findAllByUserIdIn(reporterIds);

        List<UUID> handlerIds = reports.getContent().stream()
                .map(Report::getHandledBy)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        List<AdminAccount> handlers = adminAccountRepository.findAllByIdIn(handlerIds);

        return ReportListResponse.of(reports, reporterProfiles, handlers);
    }

    @Transactional
    public void updateReport(UUID loginAdminId, UUID reportId, UpdateReportRequest request) {
        Report report = reportRepository.getById(reportId);
        report.verifyReceived();

        List<Report> sameTargetReports = reportRepository.findAllByTargetTypeAndTargetIdAndStatus(
                report.getTargetType(), report.getTargetId(), ReportStatus.RECEIVED);

        Instant now = Instant.now();
        sameTargetReports.forEach(sameTargetReport ->
                sameTargetReport.handle(request.status(), loginAdminId, request.memo(), now));
        if (request.status() == ReportStatus.RESOLVED) {
            deleteTargetOf(report);
        }
    }

    @Transactional
    public void purgeExpiredReports() {
        reportRepository.deleteAllByCreatedAtBefore(Report.expiredBefore(Instant.now()));
    }

    private void deleteTargetOf(Report report) {
        switch (report.getTargetType()) {
            case FEED -> feedRepository.findById(report.getTargetId()).ifPresent(feedRemover::remove);
            case COMMENT -> feedCommentRepository.findById(report.getTargetId()).ifPresent(commentRemover::remove);
            case USER -> {
            }
        }
    }
}
