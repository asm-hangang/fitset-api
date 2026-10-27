package com.fitset.api.report.controller.dto;

import com.fitset.api.report.usecase.CreateReportUseCase;
import com.fitset.core.domain.report.ReportReason;
import com.fitset.core.domain.report.ReportTargetType;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateReportRequest(
        @NotNull ReportTargetType targetType,
        @NotNull UUID targetId,
        @NotNull ReportReason reason,
        String detail
) {

    public CreateReportUseCase.Input toInput(UUID loginUserId) {
        return new CreateReportUseCase.Input(loginUserId, targetType, targetId, reason, detail);
    }
}
