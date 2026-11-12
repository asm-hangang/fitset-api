package com.fitset.admin.dto;

import com.fitset.domain.report.ReportStatus;
import jakarta.validation.constraints.NotNull;
import org.jspecify.annotations.Nullable;

public record UpdateReportRequest(
        @NotNull ReportStatus status,
        @Nullable String memo
) {
}
