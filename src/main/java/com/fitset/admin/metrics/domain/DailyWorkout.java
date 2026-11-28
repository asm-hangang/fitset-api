package com.fitset.admin.metrics.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailyWorkout(
        LocalDate date,
        long workoutCount,
        long userCount,
        long totalDuration,
        BigDecimal totalVolume
) {
}
