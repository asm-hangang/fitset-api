package com.fitset.admin.metrics.domain;

public record WorkoutDurationCount(
        int tenMinutes,
        long workoutCount
) {

    public int minutes() {
        return tenMinutes * 10;
    }
}
