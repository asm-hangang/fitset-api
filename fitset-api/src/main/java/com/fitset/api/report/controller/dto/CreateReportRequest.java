package com.fitset.api.report.controller.dto;

import com.fitset.api.report.CreateReportUseCase;
import com.fitset.core.domain.report.ReportReason;
import com.fitset.core.domain.report.ReportTargetType;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record CreateReportRequest(
        @NotNull ReportTargetType targetType,
        @NotNull UUID targetId,
        @NotNull ReportReason reason,
        @Nullable String detail
) {

    public CreateReportUseCase.Input toInput(UUID loginUserId) {
        return new CreateReportUseCase.Input(loginUserId, targetType, targetId, reason, detail);
    }
}
