package com.fitset.domain.stats;

import java.time.LocalDate;

public record DailyWorkout(
        LocalDate date,
        long workoutCount,
        long userCount
) {
}
