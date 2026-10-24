package com.fitset.routine.usecase;

import com.fitset.exercise.domain.Exercise;
import java.util.UUID;

public record ExerciseSummaryOutput(
        UUID exerciseId,
        String exerciseName
) {

    static ExerciseSummaryOutput of(Exercise exercise) {
        return new ExerciseSummaryOutput(exercise.getId(), exercise.getName());
    }
}
