package com.fitset.workouttemplate.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.workouttemplate.domain.WorkoutExerciseSetTemplate;
import com.fitset.workouttemplate.domain.WorkoutExerciseTemplate;
import com.fitset.workouttemplate.domain.WorkoutTemplate;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.stream.IntStream;

public record WorkoutTemplateDetailResponse(
        UUID id,
        String name,
        boolean isAiGenerated,
        List<InnerExerciseResponse> exercises
) {

    public static WorkoutTemplateDetailResponse of(WorkoutTemplate workoutTemplate, List<Exercise> exercises) {
        Map<UUID, Exercise> exerciseById = exercises.stream()
                .collect(toMap(Exercise::getId, identity()));

        return of(workoutTemplate, exerciseById);
    }

    private static WorkoutTemplateDetailResponse of(
            WorkoutTemplate workoutTemplate,
            Map<UUID, Exercise> exerciseById
    ) {
        return new WorkoutTemplateDetailResponse(
                workoutTemplate.id(),
                workoutTemplate.name(),
                workoutTemplate.aiGenerated(),
                orderedBy(workoutTemplate.exercises(),
                        (exercise, orderIndex) -> InnerExerciseResponse.of(
                                exercise, exerciseById.get(exercise.exerciseId()), orderIndex)));
    }

    private static <T, R> List<R> orderedBy(List<T> items, BiFunction<T, Integer, R> mapper) {
        return IntStream.range(0, items.size())
                .mapToObj(orderIndex -> mapper.apply(items.get(orderIndex), orderIndex))
                .toList();
    }

    public record InnerExerciseResponse(
            UUID id,
            UUID exerciseId,
            String exerciseName,
            ExerciseType exerciseType,
            int orderIndex,
            List<InnerSetResponse> sets
    ) {

        public static InnerExerciseResponse of(
                WorkoutExerciseTemplate workoutExerciseTemplate,
                Exercise exercise,
                int orderIndex
        ) {
            return new InnerExerciseResponse(
                    workoutExerciseTemplate.id(),
                    exercise.getId(),
                    exercise.getName(),
                    exercise.getExerciseType(),
                    orderIndex,
                    orderedBy(workoutExerciseTemplate.sets(), InnerSetResponse::of));
        }
    }

    public record InnerSetResponse(
            UUID id,
            int orderIndex,
            BigDecimal defaultWeight,
            int targetReps,
            int targetDuration
    ) {

        public static InnerSetResponse of(WorkoutExerciseSetTemplate set, int orderIndex) {
            return new InnerSetResponse(
                    set.id(), orderIndex, set.defaultWeight(), set.targetReps(), set.targetDuration());
        }
    }
}
