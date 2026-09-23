package com.fitset.workouttemplate.dto;

import java.time.Instant;
import java.util.UUID;

public record WorkoutTemplateSummaryResponse(
        UUID id,
        String name,
        boolean isAiGenerated,
        int exerciseCount,
        int setCount,
        Instant lastPerformedAt,
        Instant updatedAt
) {
}
