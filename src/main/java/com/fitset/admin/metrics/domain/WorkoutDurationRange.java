package com.fitset.admin.metrics.domain;

import java.util.List;
import org.jspecify.annotations.Nullable;

public enum WorkoutDurationRange {
    UNDER_20_MINUTES(0, 20),
    UNDER_40_MINUTES(20, 40),
    UNDER_60_MINUTES(40, 60),
    UNDER_90_MINUTES(60, 90),
    OVER_90_MINUTES(90, null);

    private final int minMinutes;
    private final @Nullable Integer maxMinutes;

    WorkoutDurationRange(int minMinutes, @Nullable Integer maxMinutes) {
        this.minMinutes = minMinutes;
        this.maxMinutes = maxMinutes;
    }

    public int minMinutes() {
        return minMinutes;
    }

    public @Nullable Integer maxMinutes() {
        return maxMinutes;
    }

    public long countIn(List<WorkoutDurationCount> durations) {
        return durations.stream()
                .filter(duration ->
                        duration.minutes() >= minMinutes && (maxMinutes == null || duration.minutes() < maxMinutes))
                .mapToLong(WorkoutDurationCount::workoutCount)
                .sum();
    }
}
