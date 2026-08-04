package com.fitset.workout.domain;

import java.math.BigDecimal;

public record WorkoutSetPlan(BigDecimal weight, Integer reps, Integer durationSeconds, Integer restSeconds) {
}
