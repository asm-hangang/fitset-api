package com.fitset.domain.workout;

import java.time.Instant;
import java.util.UUID;

public record RoutineLastPerformed(
        UUID routineId,
        Instant lastPerformedAt
) {
}
