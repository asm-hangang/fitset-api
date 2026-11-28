package com.fitset.core.training.domain;

import java.time.Instant;
import java.util.UUID;

public record RoutineLastPerformed(
        UUID routineId,
        Instant lastPerformedAt
) {
}
