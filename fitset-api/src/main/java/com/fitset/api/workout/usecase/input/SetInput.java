package com.fitset.api.workout.usecase.input;

import com.fitset.core.domain.workout.WorkoutExercise;
import java.math.BigDecimal;

public record SetInput(
        BigDecimal weight,
        Integer reps,
        Integer duration,
        Integer rest
) {

    public void addTo(WorkoutExercise exercise) {
        exercise.addSet(weight, reps, duration, rest == null ? 0 : rest);
    }
}
