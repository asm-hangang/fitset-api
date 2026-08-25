package com.fitset.workouttemplate.dto;

import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.workouttemplate.domain.WorkoutTemplate;
import com.fitset.workouttemplate.domain.WorkoutExerciseTemplate;
import com.fitset.workouttemplate.domain.WorkoutExerciseSetTemplate;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record WorkoutTemplateDetailResponse(
        UUID id,
        String name,
        boolean isAiGenerated,
        List<InnerExerciseResponse> exercises
) {

    public static WorkoutTemplateDetailResponse from(WorkoutTemplate workoutTemplate, Map<UUID, Exercise> exercises) {
        return new WorkoutTemplateDetailResponse(
                workoutTemplate.getId(),
                workoutTemplate.getName(),
                workoutTemplate.isAiGenerated(),
                workoutTemplate.getExercises().stream()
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

        public static InnerExerciseResponse of(WorkoutExerciseTemplate workoutExerciseTemplate, Exercise exercise) {
            return new InnerExerciseResponse(
                    workoutExerciseTemplate.getId(),
                    exercise.getId(),
                    exercise.getName(),
                    exercise.getExerciseType(),
                    workoutExerciseTemplate.getOrderIndex(),
                    workoutExerciseTemplate.getSets().stream().map(InnerSetResponse::from).toList());
        }
    }

    public record InnerSetResponse(
            UUID id,
            int orderIndex,
            BigDecimal defaultWeight,
            int targetReps,
            int targetDurationSeconds
    ) {

        public static InnerSetResponse from(WorkoutExerciseSetTemplate set) {
            return new InnerSetResponse(
                    set.getId(),
                    set.getOrderIndex(),
                    set.getDefaultWeight(),
                    set.getTargetReps(),
                    set.getTargetDuration());
        }
    }
}
