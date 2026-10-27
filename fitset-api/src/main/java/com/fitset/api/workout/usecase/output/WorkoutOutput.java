package com.fitset.api.workout.usecase.output;

import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.workout.Workout;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record WorkoutOutput(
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

    public static WorkoutOutput of(Workout workout, Routine routine) {
        return new WorkoutOutput(
                workout.getId(),
                routine == null ? null : routine.getName(),
                workout.getStartedAt(),
                workout.getEndedAt(),
                workout.pause(),
                workout.getActiveDuration(),
                workout.getExercises().size(),
                workout.getTotalVolume(),
                workout.getUpdatedAt(),
                workout.getDeletedAt());
    }
}
