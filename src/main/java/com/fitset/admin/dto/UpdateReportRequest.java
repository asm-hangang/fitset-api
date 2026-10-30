package com.fitset.admin.dto;

import com.fitset.domain.report.ReportStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateReportRequest(
        @NotNull ReportStatus status
) {
}
