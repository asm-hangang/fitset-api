package com.fitset.routine.domain;

import java.math.BigDecimal;

public record RoutineSetPlan(BigDecimal defaultWeight, Integer targetReps, Integer targetDurationSeconds) {
}
