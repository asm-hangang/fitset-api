package com.fitset.user.dto;

import com.fitset.user.domain.BodyWeightHistory;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CreateBodyWeightHistoryRequest(
        @NotNull @Positive BigDecimal weight,
        @NotNull Instant measuredAt
) {

    public BodyWeightHistory toBodyWeightHistory(UUID userId) {
        return new BodyWeightHistory(userId, weight, measuredAt);
    }
}
