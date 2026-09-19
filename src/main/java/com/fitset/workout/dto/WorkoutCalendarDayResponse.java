package com.fitset.workout.dto;

import com.fitset.workout.domain.WorkoutCalendarDay;
import java.time.LocalDate;

public record WorkoutCalendarDayResponse(
        LocalDate date,
        int workoutCount,
        int totalActiveDuration
) {

    public static WorkoutCalendarDayResponse of(WorkoutCalendarDay day) {
        return new WorkoutCalendarDayResponse(day.date(), day.workoutCount(), day.totalActiveDuration());
    }
}
