package com.fitset.api.routine.usecase.output;

import com.fitset.core.domain.exercise.Exercise;
import java.util.UUID;

public record ExerciseSummaryOutput(
        UUID exerciseId,
        String exerciseName
) {

    public static ExerciseSummaryOutput of(Exercise exercise) {
        return new ExerciseSummaryOutput(exercise.getId(), exercise.getName());
    }
}
