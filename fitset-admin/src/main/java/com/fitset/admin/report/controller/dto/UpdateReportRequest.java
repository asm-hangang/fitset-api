package com.fitset.admin.report.controller.dto;

import com.fitset.admin.report.usecase.AdminUpdateReportUseCase;
import com.fitset.core.domain.report.ReportStatus;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record UpdateReportRequest(
        @NotNull ReportStatus status
) {

    public AdminUpdateReportUseCase.Input toInput(UUID reportId) {
        return new AdminUpdateReportUseCase.Input(reportId, status);
    }
}
