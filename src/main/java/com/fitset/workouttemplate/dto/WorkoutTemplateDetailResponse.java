package com.fitset.workouttemplate.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.entity.ExerciseEntity;
import com.fitset.workouttemplate.domain.WorkoutExerciseSetTemplate;
import com.fitset.workouttemplate.domain.WorkoutExerciseTemplate;
import com.fitset.workouttemplate.domain.WorkoutTemplate;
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

    public static WorkoutTemplateDetailResponse of(
            WorkoutTemplate workoutTemplate,
            List<ExerciseEntity> exercises
    ) {
        Map<UUID, ExerciseEntity> exerciseById = exercises.stream()
                .collect(toMap(ExerciseEntity::getId, identity()));

        return new WorkoutTemplateDetailResponse(
                workoutTemplate.getId(),
                workoutTemplate.getName(),
                workoutTemplate.isAiGenerated(),
                workoutTemplate.getExercises().stream()
                        .map(exercise -> InnerExerciseResponse.of(
                                exercise, exerciseById.get(exercise.getExerciseId())))
                        .toList());
    }

    public record InnerExerciseResponse(
            UUID id,
            UUID exerciseId,
            String exerciseName,
            ExerciseType exerciseType,
            int sortOrder,
            List<InnerSetResponse> sets
    ) {

        static InnerExerciseResponse of(WorkoutExerciseTemplate workoutExercise, ExerciseEntity exercise) {
            return new InnerExerciseResponse(
                    workoutExercise.getId(),
                    exercise.getId(),
                    exercise.getName(),
                    exercise.getExerciseType(),
                    workoutExercise.getSortOrder(),
                    workoutExercise.getSets().stream().map(InnerSetResponse::of).toList());
        }
    }

    public record InnerSetResponse(
            UUID id,
            int sortOrder,
            BigDecimal defaultWeight,
            int targetReps,
            int targetDuration
    ) {

        static InnerSetResponse of(WorkoutExerciseSetTemplate set) {
            return new InnerSetResponse(set.getId(), set.getSortOrder(), set.getDefaultWeight(),
                    set.getTargetReps(), set.getTargetDuration());
        }
    }
}
