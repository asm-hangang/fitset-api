package com.fitset.workouttemplate.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toMap;

import com.fitset.exercise.domain.Exercise;
import com.fitset.workouttemplate.domain.WorkoutExerciseTemplate;
import com.fitset.workouttemplate.domain.WorkoutTemplateSummary;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record WorkoutTemplateSummaryResponse(
        UUID id,
        String name,
        boolean isAiGenerated,
        int exerciseCount,
        int setCount,
        Instant lastPerformedAt,
        Instant updatedAt,
        Instant deletedAt,
        List<InnerExerciseResponse> exercises
) {

    public static List<WorkoutTemplateSummaryResponse> ofAll(
            List<WorkoutTemplateSummary> summaries,
            List<WorkoutExerciseTemplate> workoutExercises,
            List<Exercise> exercises
    ) {
        Map<UUID, List<WorkoutExerciseTemplate>> workoutExercisesByTemplateId = workoutExercises.stream()
                .collect(groupingBy(workoutExercise -> workoutExercise.getWorkoutTemplate().getId()));
        Map<UUID, Exercise> exerciseById = exercises.stream().collect(toMap(Exercise::getId, identity()));

        return summaries.stream()
                .map(summary -> new WorkoutTemplateSummaryResponse(
                        summary.id(),
                        summary.name(),
                        summary.aiGenerated(),
                        summary.exerciseCount(),
                        summary.setCount(),
                        summary.lastPerformedAt(),
                        summary.updatedAt(),
                        summary.deletedAt(),
                        workoutExercisesByTemplateId.getOrDefault(summary.id(), List.of()).stream()
                                .map(workoutExercise -> InnerExerciseResponse.of(
                                        exerciseById.get(workoutExercise.getExerciseId())))
                                .toList()))
                .toList();
    }

    public record InnerExerciseResponse(
            UUID exerciseId,
            String exerciseName
    ) {

        static InnerExerciseResponse of(Exercise exercise) {
            return new InnerExerciseResponse(exercise.getId(), exercise.getName());
        }
    }
}
