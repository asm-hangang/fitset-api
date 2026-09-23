package com.fitset.workout.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ExerciseRecord(
        UUID exerciseId,
        BigDecimal maxWeight,
        BigDecimal maxOneRepMax,
        BigDecimal totalVolume,
        int setCount,
        Instant lastPerformedAt
) {
}
