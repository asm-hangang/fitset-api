package com.fitset.routine.dto;

import com.fitset.routine.domain.Routine;
import java.time.Instant;
import java.util.UUID;

public record RoutineSummaryResponse(
        UUID id,
        String name,
        boolean isAiGenerated,
        int exerciseCount,
        Instant updatedAt
) {

    public static RoutineSummaryResponse from(Routine routine) {
        return new RoutineSummaryResponse(
                routine.getId(),
                routine.getName(),
                routine.isAiGenerated(),
                routine.exerciseCount(),
                routine.getUpdatedAt());
    }
}
