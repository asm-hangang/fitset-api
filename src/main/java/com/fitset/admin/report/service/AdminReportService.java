package com.fitset.admin.report.service;

import com.fitset.admin.report.dto.UpdateReportRequest;
import com.fitset.core.report.domain.Report;
import com.fitset.core.report.domain.ReportStatus;
import com.fitset.core.report.repository.ReportRepository;
import com.fitset.global.common.PageQuery;
import java.time.Instant;
import java.util.List;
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

    @Transactional(readOnly = true)
    public Slice<Report> getReportPage(
            @Nullable ReportStatus status, @Nullable UUID targetUserId, PageQuery pageQuery) {
        return reportRepository.findPageByStatusAndTargetUserId(status, targetUserId, pageQuery.toPageRequest());
    }

    @Transactional
    public Report handleReport(UUID loginAdminId, UUID reportId, UpdateReportRequest request) {
        Report report = reportRepository.getById(reportId);
        report.verifyReceived();

        List<Report> sameTargetReports = reportRepository.findAllByTargetTypeAndTargetIdAndStatus(
                report.getTargetType(), report.getTargetId(), ReportStatus.RECEIVED);

        Instant now = Instant.now();
        sameTargetReports.forEach(
                sameTargetReport -> sameTargetReport.handle(request.status(), loginAdminId, request.memo(), now));

        return report;
    }

    @Transactional
    public void purgeExpiredReports() {
        reportRepository.deleteAllByCreatedAtBefore(Report.expiredBefore(Instant.now()));
    }
}
