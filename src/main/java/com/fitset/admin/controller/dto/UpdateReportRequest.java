package com.fitset.admin.controller.dto;

import com.fitset.report.domain.ReportStatus;
import com.fitset.report.usecase.AdminUpdateReportUseCase;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record UpdateReportRequest(
        @NotNull ReportStatus status
) {

    public AdminUpdateReportUseCase.Input toInput(UUID reportId) {
        return new AdminUpdateReportUseCase.Input(reportId, status);
    }
}
