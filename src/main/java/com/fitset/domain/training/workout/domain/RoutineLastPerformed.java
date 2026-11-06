package com.fitset.domain.training.workout.domain;

import java.time.Instant;
import java.util.UUID;

public record RoutineLastPerformed(
        UUID routineId,
        Instant lastPerformedAt
) {
}
