package com.fitset.admin.metrics.domain;

import java.math.BigDecimal;
import java.util.UUID;

public record UserWorkoutStat(
        UUID userId,
        long workoutCount,
        long totalDuration,
        BigDecimal totalVolume
) {
}
