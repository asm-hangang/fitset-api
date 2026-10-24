package com.fitset.routine.usecase.output;

import com.fitset.exercise.domain.Exercise;
import com.fitset.routine.domain.Routine;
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
