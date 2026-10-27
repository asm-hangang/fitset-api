package com.fitset.api.routine.usecase.output;

import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.routine.Routine;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record RoutineOutput(
        UUID id,
        String name,
        boolean isAiGenerated,
        int exerciseCount,
        int setCount,
        Instant lastPerformedAt,
        Instant updatedAt,
        Instant deletedAt,
        List<ExerciseSummaryOutput> exercises
) {

    public static RoutineOutput of(Routine routine, Instant lastPerformedAt, Map<UUID, Exercise> exerciseById) {
        return new RoutineOutput(
                routine.getId(),
                routine.getName(),
                routine.isAiGenerated(),
                routine.getExercises().size(),
                routine.setCount(),
                lastPerformedAt,
                routine.getUpdatedAt(),
                routine.getDeletedAt(),
                routine.getExercises().stream()
                        .map(routineExercise -> ExerciseSummaryOutput.of(exerciseById.get(routineExercise.getExerciseId())))
                        .toList());
    }
}
