package com.fitset.stats.usecase.output;

import com.fitset.stats.domain.DailySignup;
import com.fitset.stats.domain.DailyWorkout;
import java.time.LocalDate;

public record DailyMetricsOutput(
        LocalDate date,
        long signupCount,
        long workoutCount,
        long workoutUserCount
) {

    public static DailyMetricsOutput of(LocalDate date, DailySignup signup, DailyWorkout workout) {
        return new DailyMetricsOutput(
                date,
                signup == null ? 0 : signup.signupCount(),
                workout == null ? 0 : workout.workoutCount(),
                workout == null ? 0 : workout.userCount());
    }
}
