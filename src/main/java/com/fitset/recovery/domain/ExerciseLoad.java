package com.fitset.recovery.domain;

import java.time.Instant;
import java.util.UUID;

public record ExerciseLoad(
        UUID exerciseId,
        Instant endedAt,
        int setCount
) {
}
