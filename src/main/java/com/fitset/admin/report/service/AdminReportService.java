package com.fitset.admin.report.service;

import com.fitset.admin.auth.domain.AdminAccount;
import com.fitset.admin.auth.repository.AdminAccountRepository;
import com.fitset.admin.report.dto.ReportListResponse;
import com.fitset.admin.report.dto.UpdateReportRequest;
import com.fitset.core.report.domain.Report;
import com.fitset.core.report.domain.ReportStatus;
import com.fitset.core.report.domain.Reports;
import com.fitset.core.report.repository.ReportRepository;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.global.common.PageQuery;
import com.fitset.global.event.CommentReportResolvedEvent;
import com.fitset.global.event.FeedReportResolvedEvent;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminReportService {

    private final ReportRepository reportRepository;
    private final AdminAccountRepository adminAccountRepository;
    private final UserProfileRepository userProfileRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public ReportListResponse getReports(
            @Nullable ReportStatus status, @Nullable UUID targetUserId, PageQuery pageQuery) {
        Slice<Report> reports =
                reportRepository.findPageByStatusAndTargetUserId(status, targetUserId, pageQuery.toPageRequest());
        Reports listed = new Reports(reports.getContent());
        List<UserProfile> reporterProfiles = userProfileRepository.findAllByUserIdIn(listed.reporterIds());
        List<AdminAccount> handlers = adminAccountRepository.findAllByIdIn(listed.handlerIds());

        return ReportListResponse.of(reports, reporterProfiles, handlers);
    }

    @Transactional
    public void updateReport(UUID loginAdminId, UUID reportId, UpdateReportRequest request) {
        Report report = requireReport(reportId);
        report.verifyReceived();

        Reports sameTargetReports = new Reports(reportRepository.findAllByTargetTypeAndTargetIdAndStatus(
                report.getTargetType(), report.getTargetId(), ReportStatus.RECEIVED));
        sameTargetReports.handle(request.status(), loginAdminId, request.memo(), Instant.now());

        if (request.status().removesTarget()) {
            publishTargetRemoval(report);
        }
    }

    @Transactional
    public void purgeExpiredReports() {
        reportRepository.deleteAllByCreatedAtBefore(Report.expiredBefore(Instant.now()));
    }

    private void publishTargetRemoval(Report report) {
        switch (report.getTargetType()) {
            case FEED -> eventPublisher.publishEvent(new FeedReportResolvedEvent(report.getTargetId()));
            case COMMENT -> eventPublisher.publishEvent(new CommentReportResolvedEvent(report.getTargetId()));
            case USER -> {}
        }
    }

    private Report requireReport(UUID id) {
        return reportRepository
                .findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.REPORT_NOT_FOUND));
    }
}
