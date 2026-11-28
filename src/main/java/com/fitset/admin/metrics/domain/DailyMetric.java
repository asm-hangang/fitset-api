package com.fitset.admin.domain;

import java.time.LocalDate;

public record DailyMetric(
        LocalDate date,
        long signupCount,
        long workoutCount,
        long workoutUserCount
) {
}
