package com.fitset.api.user.body.controller.dto;

import com.fitset.api.user.body.CreateBodyWeightHistoryUseCase;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CreateBodyWeightHistoryRequest(
        @NotNull BigDecimal weight,
        @NotNull Instant measuredAt
) {

    public CreateBodyWeightHistoryUseCase.Input toInput(UUID loginUserId) {
        return new CreateBodyWeightHistoryUseCase.Input(loginUserId, weight, measuredAt);
    }
}
