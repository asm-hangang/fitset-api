package com.fitset.admin.domain;

import java.time.LocalDate;

public record DailyWorkout(
        LocalDate date,
        long workoutCount,
        long userCount
) {
}
