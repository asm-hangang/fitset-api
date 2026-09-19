package com.fitset.workout.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class OneRepMax {

    private static final int EPLEY_REP_BASE = 30;
    private static final BigDecimal EPLEY_DIVISOR = BigDecimal.valueOf(EPLEY_REP_BASE);
    private static final int SCALE = 2;

    private OneRepMax() {}

    public static BigDecimal of(BigDecimal weight, Integer reps) {
        if (weight == null || reps == null) {
            return null;
        }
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
