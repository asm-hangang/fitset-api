package com.fitset.stats.domain;

public record WorkoutTotal(
        int workoutCount,
        int workoutDays,
        int totalActiveDuration
) {
}
