package com.fitset.admin.dto;

import com.fitset.report.domain.ReportStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateReportRequest(
        @NotNull ReportStatus status
) {
}
