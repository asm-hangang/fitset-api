package com.fitset.user.bodyweight.dto;

import com.fitset.user.bodyweight.domain.BodyWeightHistory;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record BodyWeightHistoryResponse(
        UUID id,
        BigDecimal weightKg,
        Instant measuredAt
) {

    public static BodyWeightHistoryResponse from(BodyWeightHistory log) {
        return new BodyWeightHistoryResponse(log.getId(), log.getWeight(), log.getMeasuredAt());
    }
}
