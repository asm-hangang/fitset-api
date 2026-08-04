package com.fitset.routine.dto;

import com.fitset.routine.domain.Routine;
import com.fitset.routine.domain.RoutineExercise;
import com.fitset.routine.domain.RoutineSet;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record RoutineDetailResponse(
        UUID id,
        String name,
        boolean isAiGenerated,
        List<ExerciseResponse> exercises) {

    public static RoutineDetailResponse from(Routine routine) {
        return new RoutineDetailResponse(
                routine.getId(),
                routine.getName(),
                routine.isAiGenerated(),
                routine.getExercises().stream().map(ExerciseResponse::from).toList());
    }

    public record ExerciseResponse(
            UUID id,
            UUID exerciseId,
            String exerciseName,
            int orderIndex,
            List<SetResponse> sets) {

        public static ExerciseResponse from(RoutineExercise routineExercise) {
            return new ExerciseResponse(
                    routineExercise.getId(),
                    routineExercise.getExercise().getId(),
                    routineExercise.getExercise().getName(),
                    routineExercise.getOrderIndex(),
                    routineExercise.getSets().stream().map(SetResponse::from).toList());
        }
    }

    public record SetResponse(
            UUID id, int orderIndex, BigDecimal defaultWeight, Integer targetReps, Integer targetDurationSeconds) {

        public static SetResponse from(RoutineSet set) {
            return new SetResponse(
                    set.getId(),
                    set.getOrderIndex(),
                    set.getDefaultWeight(),
                    set.getTargetReps(),
                    set.getTargetDurationSeconds());
        }
    }
}
