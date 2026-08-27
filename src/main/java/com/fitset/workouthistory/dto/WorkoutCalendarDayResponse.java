package com.fitset.workouthistory.dto;

import java.time.LocalDate;

public record WorkoutCalendarDayResponse(
        LocalDate date,
        int workoutCount,
        int totalActiveDuration
) {
}
