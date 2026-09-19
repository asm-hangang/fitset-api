package com.fitset.stats.domain;

import java.math.BigDecimal;
import java.util.UUID;

public record ExerciseVolume(
        UUID exerciseId,
        int setCount,
        int reps,
        BigDecimal volume
) {
}
