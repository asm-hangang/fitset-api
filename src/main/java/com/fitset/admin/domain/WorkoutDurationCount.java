package com.fitset.admin.domain;

public record WorkoutDurationCount(
        int tenMinutes,
        long workoutCount
) {

    public int minutes() {
        return tenMinutes * 10;
    }
}
