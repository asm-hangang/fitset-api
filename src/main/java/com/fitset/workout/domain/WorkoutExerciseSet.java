package com.fitset.workout.domain;

import java.math.BigDecimal;
import java.util.UUID;

public record WorkoutExerciseSet(
        UUID id,
        BigDecimal weight,
        int reps,
        int duration,
        int rest
) {
}
