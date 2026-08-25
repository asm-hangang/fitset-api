package com.fitset.user.bodyweight.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.Instant;

public record BodyWeightHistoryCreateRequest(
        @NotNull @Positive BigDecimal weightKg,
        @NotNull Instant measuredAt
) {
}
