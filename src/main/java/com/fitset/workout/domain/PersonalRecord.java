package com.fitset.workout.domain;

import com.fitset.exercise.domain.ExerciseType;
import java.math.BigDecimal;
import java.util.UUID;

public record PersonalRecord(
        UUID exerciseId,
        ExerciseType exerciseType,
        UUID setId,
        BigDecimal weight,
        Integer reps,
        Integer duration,
        BigDecimal oneRepMax
) {
}
