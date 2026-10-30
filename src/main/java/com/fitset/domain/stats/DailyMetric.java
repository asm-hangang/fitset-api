package com.fitset.domain.stats;

import java.time.LocalDate;

public record DailyMetric(
        LocalDate date,
        long signupCount,
        long workoutCount,
        long workoutUserCount
) {
}
