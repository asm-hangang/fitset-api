package com.fitset.user.bodyweight;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.Instant;

public record BodyWeightLogCreateRequest(
        @NotNull @Positive BigDecimal weightKg,
        @NotNull Instant measuredAt
) {
}
