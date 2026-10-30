package com.fitset.admin.report.dto;

import com.fitset.core.domain.report.ReportStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateReportRequest(
        @NotNull ReportStatus status
) {
}
