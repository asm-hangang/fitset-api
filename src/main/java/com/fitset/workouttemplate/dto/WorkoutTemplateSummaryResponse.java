package com.fitset.workouttemplate.dto;

import com.fitset.workouttemplate.domain.WorkoutTemplate;
import java.time.Instant;
import java.util.UUID;

public record WorkoutTemplateSummaryResponse(
        UUID id,
        String name,
        boolean isAiGenerated,
        int exerciseCount,
        Instant updatedAt
) {

    public static WorkoutTemplateSummaryResponse of(WorkoutTemplate workoutTemplate) {
        return new WorkoutTemplateSummaryResponse(
                workoutTemplate.getId(),
                workoutTemplate.getName(),
                workoutTemplate.isAiGenerated(),
                workoutTemplate.getExercises().size(),
                workoutTemplate.getUpdatedAt());
    }
}
