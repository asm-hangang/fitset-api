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
        List<InnerExerciseResponse> exercises) {

    public static RoutineDetailResponse from(Routine routine) {
        return new RoutineDetailResponse(
                routine.getId(),
                routine.getName(),
                routine.isAiGenerated(),
                routine.getExercises().stream().map(InnerExerciseResponse::from).toList());
    }

    public record InnerExerciseResponse(
            UUID id,
            UUID exerciseId,
            String exerciseName,
            int orderIndex,
            List<InnerSetResponse> sets) {

        public static InnerExerciseResponse from(RoutineExercise routineExercise) {
            return new InnerExerciseResponse(
                    routineExercise.getId(),
                    routineExercise.getExercise().getId(),
                    routineExercise.getExercise().getName(),
                    routineExercise.getOrderIndex(),
                    routineExercise.getSets().stream().map(InnerSetResponse::from).toList());
        }
    }

    public record InnerSetResponse(
            UUID id, int orderIndex, BigDecimal defaultWeight, Integer targetReps, Integer targetDurationSeconds) {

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
