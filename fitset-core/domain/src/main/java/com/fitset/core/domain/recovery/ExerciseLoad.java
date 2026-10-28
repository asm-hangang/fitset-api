package com.fitset.core.domain.recovery;

import java.time.Instant;
import java.util.UUID;

public record ExerciseLoad(
        UUID exerciseId,
        Instant endedAt,
        long setCount
) {
}
