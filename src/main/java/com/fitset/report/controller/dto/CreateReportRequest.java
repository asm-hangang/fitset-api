package com.fitset.report.controller.dto;

import com.fitset.report.domain.ReportReason;
import com.fitset.report.domain.ReportTargetType;
import com.fitset.report.usecase.CreateReportUseCase;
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
