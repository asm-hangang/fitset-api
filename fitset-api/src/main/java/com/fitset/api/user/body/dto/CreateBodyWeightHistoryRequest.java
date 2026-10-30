package com.fitset.api.user.body.dto;

import com.fitset.core.domain.user.body.BodyWeightHistory;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CreateBodyWeightHistoryRequest(
        @NotNull BigDecimal weight,
        @NotNull Instant measuredAt
) {

    public BodyWeightHistory toBodyWeightHistory(UUID userId) {
        return new BodyWeightHistory(userId, weight, measuredAt);
    }
}
