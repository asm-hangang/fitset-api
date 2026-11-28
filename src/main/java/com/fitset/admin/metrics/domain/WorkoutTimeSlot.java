package com.fitset.admin.metrics.domain;

import java.time.DayOfWeek;

public record WorkoutTimeSlot(
        DayOfWeek dayOfWeek,
        int hour,
        long workoutCount
) {

    private static final int SQL_SUNDAY = 1;

    public WorkoutTimeSlot(int sqlDayOfWeek, int hour, long workoutCount) {
        this(DayOfWeek.SUNDAY.plus(sqlDayOfWeek - SQL_SUNDAY), hour, workoutCount);
    }
}
