package com.fitset.workout.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ExerciseSetHistory(
        UUID id,
        Instant createdAt,
        int orderIndex,
        BigDecimal weight,
        Integer reps,
        Integer duration,
        int rest
) {
}
