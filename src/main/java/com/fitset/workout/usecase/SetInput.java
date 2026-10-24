package com.fitset.workout.usecase;

import com.fitset.workout.domain.WorkoutExercise;
import java.math.BigDecimal;

public record SetInput(
        BigDecimal weight,
        Integer reps,
        Integer duration,
        Integer rest
) {

    void addTo(WorkoutExercise exercise) {
        exercise.addSet(weight, reps, duration, rest == null ? 0 : rest);
    }
}
