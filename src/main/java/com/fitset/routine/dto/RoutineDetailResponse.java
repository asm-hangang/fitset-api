package com.fitset.routine.dto;

import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.routine.domain.Routine;
import com.fitset.routine.domain.RoutineExercise;
import com.fitset.routine.domain.RoutineSet;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record RoutineDetailResponse(
        UUID id,
        String name,
        boolean isAiGenerated,
        List<InnerExerciseResponse> exercises
) {

    public static RoutineDetailResponse from(Routine routine, Map<UUID, Exercise> exercises) {
        return new RoutineDetailResponse(
                routine.getId(),
                routine.getName(),
                routine.isAiGenerated(),
                routine.getExercises().stream()
                        .map(exercise -> InnerExerciseResponse.of(exercise, exercises.get(exercise.getExerciseId())))
                        .toList());
    }

    public record InnerExerciseResponse(
            UUID id,
            UUID exerciseId,
            String exerciseName,
            ExerciseType exerciseType,
            int orderIndex,
            List<InnerSetResponse> sets
    ) {

        public static InnerExerciseResponse of(RoutineExercise routineExercise, Exercise exercise) {
            return new InnerExerciseResponse(
                    routineExercise.getId(),
                    exercise.getId(),
                    exercise.getName(),
                    exercise.getExerciseType(),
                    routineExercise.getOrderIndex(),
                    routineExercise.getSets().stream().map(InnerSetResponse::from).toList());
        }
    }

    public record InnerSetResponse(
            UUID id,
            int orderIndex,
            BigDecimal defaultWeight,
            int targetReps,
            int targetDurationSeconds
    ) {

        public static InnerSetResponse from(RoutineSet set) {
            return new InnerSetResponse(
                    set.getId(),
                    set.getOrderIndex(),
                    set.getDefaultWeight(),
                    set.getTargetReps(),
                    set.getTargetDurationSeconds());
        }
    }
}
