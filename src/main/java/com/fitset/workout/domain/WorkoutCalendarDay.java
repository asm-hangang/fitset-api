package com.fitset.workout.domain;

import java.time.LocalDate;

public record WorkoutCalendarDay(
        LocalDate date,
        int workoutCount,
        int totalActiveDuration
) {
}
