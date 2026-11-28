package com.fitset.core.training.dto;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.training.domain.Routine;
import com.fitset.core.training.domain.RoutineLastPerformed;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Slice;

public record RoutineListResponse(
        List<RoutineResponse> items,
        boolean hasNext
) {

    public record RoutineResponse(
            UUID id,
            String name,
            boolean isAiGenerated,
            int exerciseCount,
            int setCount,
            @Nullable Instant lastPerformedAt,
            Instant updatedAt,
            @Nullable Instant deletedAt,
            List<ExerciseResponse> exercises
    ) {
    }

    public record ExerciseResponse(
            UUID exerciseId,
            String exerciseName
    ) {
    }

    public static RoutineListResponse of(
            Slice<Routine> routines,
            List<RoutineLastPerformed> lastPerformed,
            List<Exercise> exercises
    ) {
        Map<UUID, Instant> lastPerformedAtByRoutineId = lastPerformed.stream()
                .collect(toMap(RoutineLastPerformed::routineId, RoutineLastPerformed::lastPerformedAt));
        Map<UUID, Exercise> exerciseById = exercises.stream().collect(toMap(Exercise::getId, identity()));

        return new RoutineListResponse(
                routines.getContent().stream()
                        .map(routine ->
                                toRoutine(routine, lastPerformedAtByRoutineId.get(routine.getId()), exerciseById))
                        .toList(),
                routines.hasNext());
    }

    private static RoutineResponse toRoutine(
            Routine routine,
            @Nullable Instant lastPerformedAt,
            Map<UUID, Exercise> exerciseById
    ) {
        return new RoutineResponse(
                routine.getId(),
                routine.getName(),
                routine.isAiGenerated(),
                routine.getExercises().size(),
                routine.setCount(),
                lastPerformedAt,
                routine.getUpdatedAt(),
                routine.getDeletedAt(),
                routine.getExercises().stream()
                        .map(routineExercise -> requireNonNull(exerciseById.get(routineExercise.getExerciseId())))
                        .map(exercise -> new ExerciseResponse(exercise.getId(), exercise.getName()))
                        .toList());
    }
}
