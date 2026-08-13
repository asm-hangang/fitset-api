package com.fitset.workout;

import java.math.BigDecimal;

public record WorkoutSetPlan(
        BigDecimal weight,
        Integer reps,
        Integer durationSeconds,
        Integer restSeconds
) {
}
