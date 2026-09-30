package com.fitset.workouttemplate.dto;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.workouttemplate.domain.WorkoutExerciseTemplate;
import com.fitset.workouttemplate.domain.WorkoutTemplate;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record CreateWorkoutTemplateRequest(
        @NotNull UUID clientId,
        @NotBlank String name,
        Boolean isAiGenerated,
        @NotEmpty @Size(max = 100) @Valid List<InnerExerciseRequest> exercises
) {

    public Set<UUID> exerciseIds() {
        return exercises.stream().map(InnerExerciseRequest::exerciseId).collect(toUnmodifiableSet());
    }

    public WorkoutTemplate toWorkoutTemplate(UUID userId) {
        WorkoutTemplate workoutTemplate =
                new WorkoutTemplate(userId, clientId, name, Boolean.TRUE.equals(isAiGenerated));
        exercises.forEach(exercise -> exercise.addTo(workoutTemplate));

        return workoutTemplate;
    }

    public record InnerExerciseRequest(
            @NotNull UUID exerciseId,
            @NotEmpty @Size(max = 100) @Valid List<InnerSetRequest> sets
    ) {

        private void addTo(WorkoutTemplate workoutTemplate) {
            WorkoutExerciseTemplate added = workoutTemplate.addExercise(exerciseId);
            sets.forEach(set -> set.addTo(added));
        }
    }

    public record InnerSetRequest(
            @PositiveOrZero BigDecimal defaultWeight,
            @PositiveOrZero Integer targetReps,
            @PositiveOrZero Integer targetDuration
    ) {

        private void addTo(WorkoutExerciseTemplate exercise) {
            exercise.addSet(defaultWeight == null ? BigDecimal.ZERO : defaultWeight,
                    targetReps == null ? 0 : targetReps,
                    targetDuration == null ? 0 : targetDuration);
        }
    }
}
