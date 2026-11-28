package com.fitset.admin.metrics.domain;

import java.time.LocalDate;

public record DailyMetric(
        LocalDate date,
        long signupCount,
        long workoutCount,
        long workoutUserCount
) {
}
