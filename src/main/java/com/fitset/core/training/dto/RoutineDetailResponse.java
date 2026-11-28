package com.fitset.core.training.dto;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.ExerciseType;
import com.fitset.core.training.domain.Routine;
import com.fitset.core.training.domain.RoutineExercise;
import com.fitset.core.training.domain.RoutineSet;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record RoutineDetailResponse(
        UUID id,
        String name,
        boolean isAiGenerated,
        List<ExerciseResponse> exercises
) {

    public record ExerciseResponse(
            UUID id,
            UUID exerciseId,
            String exerciseName,
            ExerciseType exerciseType,
            int sortOrder,
            List<SetResponse> sets
    ) {
    }

    public record SetResponse(
            UUID id,
            int sortOrder,
            BigDecimal defaultWeight,
            int targetReps,
            int targetDuration
    ) {
    }

    public static RoutineDetailResponse of(Routine routine, List<Exercise> exercises) {
        Map<UUID, Exercise> exerciseById = exercises.stream().collect(toMap(Exercise::getId, identity()));

        return new RoutineDetailResponse(
                routine.getId(),
                routine.getName(),
                routine.isAiGenerated(),
                routine.getExercises().stream()
                        .map(routineExercise -> toExercise(
                                routineExercise, requireNonNull(exerciseById.get(routineExercise.getExerciseId()))))
                        .toList());
    }

    private static ExerciseResponse toExercise(RoutineExercise routineExercise, Exercise exercise) {
        return new ExerciseResponse(
                routineExercise.getId(),
                exercise.getId(),
                exercise.getName(),
                exercise.getExerciseType(),
                routineExercise.getSortOrder(),
                routineExercise.getSets().stream().map(RoutineDetailResponse::toSet).toList());
    }

    private static SetResponse toSet(RoutineSet set) {
        return new SetResponse(
                set.getId(),
                set.getSortOrder(),
                set.getDefaultWeight(),
                set.getTargetReps(),
                set.getTargetDuration());
    }
}
