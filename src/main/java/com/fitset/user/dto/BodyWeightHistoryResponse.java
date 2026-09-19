package com.fitset.user.dto;

import com.fitset.user.domain.BodyWeightHistory;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record BodyWeightHistoryResponse(
        UUID id,
        BigDecimal weight,
        Instant measuredAt
) {

    public static BodyWeightHistoryResponse from(BodyWeightHistory bodyWeightHistory) {
        return new BodyWeightHistoryResponse(
                bodyWeightHistory.id(), bodyWeightHistory.weight(), bodyWeightHistory.measuredAt());
    }
}
