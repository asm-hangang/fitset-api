package com.fitset.admin.controller;

import com.fitset._common.dto.PaginationResponse;
import com.fitset.admin.dto.AdminReportResponse;
import com.fitset.admin.dto.UpdateReportRequest;
import com.fitset.report.domain.ReportStatus;
import com.fitset.report.service.ReportService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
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

    private final ReportService reportService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/reports")
    public PaginationResponse<AdminReportResponse> getReports(
            @RequestParam(required = false) ReportStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return reportService.getReports(status, page, limit);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PatchMapping("/api/v1/admin/reports/{reportId}")
    public void updateReport(
            @PathVariable UUID reportId,
            @Valid @RequestBody UpdateReportRequest request
    ) {
        reportService.updateReport(reportId, request);
    }
}
