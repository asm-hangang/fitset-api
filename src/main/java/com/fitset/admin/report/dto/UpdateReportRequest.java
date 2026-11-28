package com.fitset.admin.report.dto;

import com.fitset.core.report.domain.ReportStatus;
import jakarta.validation.constraints.NotNull;
import org.jspecify.annotations.Nullable;

public record UpdateReportRequest(
        @NotNull ReportStatus status,
        @Nullable String memo
) {
}
