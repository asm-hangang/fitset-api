package com.fitset.admin.report.controller;

import com.fitset.admin.report.dto.ReportListResponse;
import com.fitset.admin.report.dto.UpdateReportRequest;
import com.fitset.admin.report.service.AdminReportService;
import com.fitset.core.report.domain.ReportStatus;
import com.fitset.global.common.PageQuery;
import com.fitset.global.security.LoginAdmin;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AdminReportController {

    private final AdminReportService adminReportService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/reports")
    public ReportListResponse getReports(
            @RequestParam @Nullable ReportStatus status,
            @RequestParam @Nullable UUID targetUserId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return adminReportService.getReports(status, targetUserId, PageQuery.of(page, limit));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PatchMapping("/api/v1/admin/reports/{reportId}")
    public void updateReport(
            @LoginAdmin UUID loginAdminId,
            @PathVariable UUID reportId,
            @Valid @RequestBody UpdateReportRequest request
    ) {
        adminReportService.updateReport(loginAdminId, reportId, request);
    }
}
