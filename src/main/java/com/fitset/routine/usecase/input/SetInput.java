package com.fitset.routine.usecase.input;

import com.fitset.routine.domain.RoutineExercise;
import java.math.BigDecimal;

public record SetInput(
        BigDecimal defaultWeight,
        Integer targetReps,
        Integer targetDuration
) {

    public void addTo(RoutineExercise exercise) {
        exercise.addSet(defaultWeight == null ? BigDecimal.ZERO : defaultWeight,
                targetReps == null ? 0 : targetReps,
                targetDuration == null ? 0 : targetDuration);
    }
}
