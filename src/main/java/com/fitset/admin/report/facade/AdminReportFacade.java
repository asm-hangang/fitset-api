package com.fitset.admin.report.facade;

import com.fitset.admin.auth.domain.AdminAccount;
import com.fitset.admin.auth.service.AdminAuthService;
import com.fitset.admin.report.dto.ReportListResponse;
import com.fitset.admin.report.dto.UpdateReportRequest;
import com.fitset.admin.report.service.AdminReportService;
import com.fitset.core.report.domain.Report;
import com.fitset.core.report.domain.ReportStatus;
import com.fitset.core.social.service.CommentService;
import com.fitset.core.social.service.FeedService;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.service.ProfileService;
import com.fitset.global.common.PageQuery;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminReportFacade {

    private final AdminReportService adminReportService;
    private final AdminAuthService adminAuthService;
    private final ProfileService profileService;
    private final FeedService feedService;
    private final CommentService commentService;

    @Transactional(readOnly = true)
    public ReportListResponse getReports(
            @Nullable ReportStatus status, @Nullable UUID targetUserId, PageQuery pageQuery) {
        Slice<Report> reports = adminReportService.getReportPage(status, targetUserId, pageQuery);
        List<UserProfile> reporterProfiles = profileService.getProfilesByUserIds(reporterIdsOf(reports));
        List<AdminAccount> handlers = adminAuthService.getAdminsByIds(handlerIdsOf(reports));

        return ReportListResponse.of(reports, reporterProfiles, handlers);
    }

    @Transactional
    public void updateReport(UUID loginAdminId, UUID reportId, UpdateReportRequest request) {
        Report report = adminReportService.handleReport(loginAdminId, reportId, request);
        if (request.status() == ReportStatus.RESOLVED) {
            deleteTargetOf(report);
        }
    }

    private void deleteTargetOf(Report report) {
        switch (report.getTargetType()) {
            case FEED -> feedService.deleteFeedIfPresent(report.getTargetId());
            case COMMENT -> commentService.deleteCommentIfPresent(report.getTargetId());
            case USER -> {}
        }
    }

    private static List<UUID> reporterIdsOf(Slice<Report> reports) {
        return reports.getContent().stream().map(Report::getReporterId).toList();
    }

    private static List<UUID> handlerIdsOf(Slice<Report> reports) {
        return reports.getContent().stream()
                .map(Report::getHandledBy)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }
}
