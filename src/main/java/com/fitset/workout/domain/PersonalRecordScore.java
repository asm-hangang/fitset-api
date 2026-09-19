package com.fitset.workout.domain;

import com.fitset.exercise.domain.ExerciseType;
import java.math.BigDecimal;
import java.math.RoundingMode;

public final class PersonalRecordScore {

    private static final int EPLEY_REP_BASE = 30;
    private static final BigDecimal EPLEY_DIVISOR = BigDecimal.valueOf(EPLEY_REP_BASE);
    private static final int SCALE = 2;

    private PersonalRecordScore() {}

    public static BigDecimal of(ExerciseType exerciseType, BigDecimal weight, int reps, int duration) {
        return switch (exerciseType) {
            case WEIGHT_AND_REPS -> estimatedOneRepMax(weight, reps);
            case REPS_ONLY -> BigDecimal.valueOf(reps);
            case DURATION -> BigDecimal.valueOf(duration);
        };
    }

    public static BigDecimal estimatedOneRepMax(BigDecimal weight, int reps) {
        if (needsNoConversion(reps)) {
            return weight.setScale(SCALE, RoundingMode.HALF_UP);
        }

        return byEpley(weight, reps);
    }

    private static boolean needsNoConversion(int reps) {
        return reps <= 1;
    }

    private static BigDecimal byEpley(BigDecimal weight, int reps) {
        return weight.multiply(BigDecimal.valueOf(EPLEY_REP_BASE + reps))
                .divide(EPLEY_DIVISOR, SCALE, RoundingMode.HALF_UP);
    }
}
