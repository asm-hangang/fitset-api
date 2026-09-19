package com.fitset.workouttemplate.domain;

import java.math.BigDecimal;
import java.util.UUID;

public record WorkoutExerciseSetTemplate(
        UUID id,
        BigDecimal defaultWeight,
        int targetReps,
        int targetDuration
) {
}
