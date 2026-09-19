package com.fitset.workouttemplate.domain;

import static java.util.stream.Collectors.toUnmodifiableSet;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record NewWorkoutTemplate(
        UUID userId,
        String name,
        boolean aiGenerated,
        List<NewWorkoutExerciseTemplate> exercises
) {

    public Set<UUID> exerciseIds() {
        return exercises.stream().map(NewWorkoutExerciseTemplate::exerciseId).collect(toUnmodifiableSet());
    }

    public record NewWorkoutExerciseTemplate(
            UUID exerciseId,
            List<NewWorkoutSetTemplate> sets
    ) {
    }

    public record NewWorkoutSetTemplate(
            BigDecimal defaultWeight,
            int targetReps,
            int targetDuration
    ) {
    }
}
