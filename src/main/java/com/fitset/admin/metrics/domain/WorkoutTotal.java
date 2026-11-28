package com.fitset.admin.domain;

import java.math.BigDecimal;

public record WorkoutTotal(
        long workoutCount,
        long userCount,
        long totalDuration,
        BigDecimal totalVolume
) {
}
