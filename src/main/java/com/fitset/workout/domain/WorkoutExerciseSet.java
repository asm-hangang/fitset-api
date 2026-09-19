package com.fitset.workout.domain;

import java.math.BigDecimal;
import java.util.UUID;

public record WorkoutExerciseSet(
        UUID id,
        BigDecimal weight,
        Integer reps,
        Integer duration,
        int rest
) {
}
