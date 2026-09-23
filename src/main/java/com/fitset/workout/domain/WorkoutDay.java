package com.fitset.workout.domain;

import java.time.LocalDate;

public record WorkoutDay(
        LocalDate date,
        int workoutCount,
        int totalActiveDuration
) {
}
