package com.fitset.workout.dto;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

public record WorkoutSummaryResponse(
        UUID id,
        Instant startedAt,
        Instant endedAt,
        int pause,
        int activeDuration,
        int exerciseCount
) {

    public WorkoutSummaryResponse(
            UUID id,
            Instant startedAt,
            Instant endedAt,
            int activeDuration,
            int exerciseCount
    ) {
        this(id, startedAt, endedAt, pauseOf(startedAt, endedAt, activeDuration), activeDuration, exerciseCount);
    }

    static int pauseOf(Instant startedAt, Instant endedAt, int activeDuration) {
        return (int) Duration.between(startedAt, endedAt).toSeconds() - activeDuration;
    }
}
