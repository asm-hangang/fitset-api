package com.fitset.routine.dto;

import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.dto.ExerciseSummary;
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
        List<InnerExerciseResponse> exercises) {

    public static RoutineDetailResponse from(Routine routine, Map<UUID, ExerciseSummary> summaries) {
        return new RoutineDetailResponse(
                routine.getId(),
                routine.getName(),
                routine.isAiGenerated(),
                routine.getExercises().stream()
                        .map(exercise -> InnerExerciseResponse.of(exercise, summaries.get(exercise.getExerciseId())))
                        .toList());
    }

    /** @param exerciseType 세트 값이 0 으로 채워지므로, 어느 값이 유효한지 판단할 근거로 함께 내보낸다. */
    public record InnerExerciseResponse(
            UUID id,
            UUID exerciseId,
            String exerciseName,
            ExerciseType exerciseType,
            int orderIndex,
            List<InnerSetResponse> sets) {

        public static InnerExerciseResponse of(RoutineExercise routineExercise, ExerciseSummary summary) {
            return new InnerExerciseResponse(
                    routineExercise.getId(),
                    summary.id(),
                    summary.name(),
                    summary.exerciseType(),
                    routineExercise.getOrderIndex(),
                    routineExercise.getSets().stream().map(InnerSetResponse::from).toList());
        }
    }

    public record InnerSetResponse(
            UUID id, int orderIndex, BigDecimal defaultWeight, int targetReps, int targetDurationSeconds) {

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
