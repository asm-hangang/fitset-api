package com.fitset.workout;

import java.time.Instant;
import java.util.UUID;

public record WorkoutSummaryResponse(
        UUID id,
        Instant startedAt,
        Instant endedAt,
        int activeDurationSeconds,
        int exerciseCount
) {

    public static WorkoutSummaryResponse from(Workout workout) {
        return new WorkoutSummaryResponse(
                workout.getId(),
                workout.getStartedAt(),
                workout.getEndedAt(),
                workout.getActiveDurationSeconds(),
                workout.exerciseCount());
    }
}
