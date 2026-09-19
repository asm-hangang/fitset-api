package com.fitset.workout.domain;

import com.fitset.exercise.domain.ExerciseType;
import java.math.BigDecimal;
import java.util.UUID;

public record PersonalRecord(
        UUID exerciseId,
        ExerciseType exerciseType,
        UUID setId,
        BigDecimal weight,
        int reps,
        int duration,
        BigDecimal score
) {

    public BigDecimal estimatedOneRepMax() {
        return exerciseType == ExerciseType.WEIGHT_AND_REPS ? score : null;
    }
}
