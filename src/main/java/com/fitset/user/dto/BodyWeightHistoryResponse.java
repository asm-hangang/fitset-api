package com.fitset.user.dto;

import com.fitset.user.domain.BodyWeightHistory;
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
