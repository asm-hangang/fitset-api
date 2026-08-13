package com.fitset.routine;

import java.math.BigDecimal;

public record RoutineSetPlan(
        BigDecimal defaultWeight,
        Integer targetReps,
        Integer targetDurationSeconds
) {
}
