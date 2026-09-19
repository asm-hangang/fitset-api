package com.fitset.workout.dto;

import com.fitset.workout.domain.Workout;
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

    public static WorkoutSummaryResponse of(Workout workout) {
        return new WorkoutSummaryResponse(
                workout.id(),
                workout.startedAt(),
                workout.endedAt(),
                workout.pause(),
                workout.activeDuration(),
                workout.exerciseCount());
    }
}
