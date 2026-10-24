package com.fitset.routine.usecase.output;

import com.fitset.exercise.domain.Exercise;
import java.util.UUID;

public record ExerciseSummaryOutput(
        UUID exerciseId,
        String exerciseName
) {

    public static ExerciseSummaryOutput of(Exercise exercise) {
        return new ExerciseSummaryOutput(exercise.getId(), exercise.getName());
    }
}
