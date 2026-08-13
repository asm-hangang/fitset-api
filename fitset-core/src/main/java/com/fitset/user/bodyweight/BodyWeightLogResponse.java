package com.fitset.user.bodyweight;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record BodyWeightLogResponse(
        UUID id,
        BigDecimal weightKg,
        Instant measuredAt
) {

    public static BodyWeightLogResponse from(BodyWeightLog log) {
        return new BodyWeightLogResponse(log.getId(), log.getWeightKg(), log.getMeasuredAt());
    }
}
