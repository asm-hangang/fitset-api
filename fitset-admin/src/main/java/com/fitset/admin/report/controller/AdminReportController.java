package com.fitset.admin.report.controller;

import com.fitset.admin.report.controller.dto.UpdateReportRequest;
import com.fitset.admin.report.usecase.AdminGetReportsUseCase;
import com.fitset.admin.report.usecase.AdminUpdateReportUseCase;
import com.fitset.core.domain.report.ReportStatus;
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

    private final AdminGetReportsUseCase adminGetReportsUseCase;
    private final AdminUpdateReportUseCase adminUpdateReportUseCase;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/reports")
    public AdminGetReportsUseCase.Output getReports(
            @RequestParam @Nullable ReportStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return adminGetReportsUseCase.execute(new AdminGetReportsUseCase.Input(status, page, limit));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PatchMapping("/api/v1/admin/reports/{reportId}")
    public void updateReport(
            @PathVariable UUID reportId,
            @Valid @RequestBody UpdateReportRequest request
    ) {
        adminUpdateReportUseCase.execute(request.toInput(reportId));
    }
}
