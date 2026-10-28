package com.fitset.core.domain.stats;

import java.time.LocalDate;

public record DailyMetric(
        LocalDate date,
        long signupCount,
        long workoutCount,
        long workoutUserCount
) {
}
