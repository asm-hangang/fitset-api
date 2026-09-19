package com.fitset.user.dto;

import com.fitset.user.domain.NewBodyWeightHistory;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CreateBodyWeightHistoryRequest(
        @NotNull @Positive BigDecimal weight,
        @NotNull Instant measuredAt
) {

    public NewBodyWeightHistory toNewBodyWeightHistory(UUID userId) {
        return new NewBodyWeightHistory(userId, weight, measuredAt);
    }
}
