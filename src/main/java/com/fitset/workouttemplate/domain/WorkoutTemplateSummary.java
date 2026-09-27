package com.fitset.workouttemplate.domain;

import java.time.Instant;
import java.util.UUID;

public record WorkoutTemplateSummary(
        UUID id,
        String name,
        boolean aiGenerated,
        int exerciseCount,
        int setCount,
        Instant lastPerformedAt,
        Instant updatedAt,
        Instant deletedAt
) {
}
