package com.fitset.workout.dto;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

public record WorkoutSummaryResponse(
        UUID id,
        String routineName,
        Instant startedAt,
        Instant endedAt,
        int pause,
        int activeDuration,
        int exerciseCount,
        BigDecimal totalVolume,
        Instant updatedAt,
        Instant deletedAt
) {

    public WorkoutSummaryResponse(
            UUID id,
            String routineName,
            Instant startedAt,
            Instant endedAt,
            int activeDuration,
            int exerciseCount,
            BigDecimal totalVolume,
            Instant updatedAt,
            Instant deletedAt
    ) {
        this(id,
                routineName,
                startedAt,
                endedAt,
                pauseOf(startedAt, endedAt, activeDuration),
                activeDuration,
                exerciseCount,
                totalVolume,
                updatedAt,
                deletedAt);
    }

    static int pauseOf(Instant startedAt, Instant endedAt, int activeDuration) {
        return (int) Duration.between(startedAt, endedAt).toSeconds() - activeDuration;
    }
}
