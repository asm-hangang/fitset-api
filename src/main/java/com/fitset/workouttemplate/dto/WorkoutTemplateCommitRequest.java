package com.fitset.workouttemplate.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record WorkoutTemplateCommitRequest(
        @NotBlank String name,
        Boolean isAiGenerated,
        @NotEmpty @Size(max = 100) @Valid List<InnerExerciseRequest> exercises
) {

    public List<UUID> exerciseIds() {
        return exercises.stream().map(InnerExerciseRequest::exerciseId).distinct().toList();
    }

    public record InnerExerciseRequest(
            @NotNull UUID exerciseId,
            @NotEmpty @Size(max = 100) @Valid List<InnerSetRequest> sets
    ) {
    }

    public record InnerSetRequest(
            @PositiveOrZero BigDecimal defaultWeight,
            @PositiveOrZero Integer targetReps,
            @PositiveOrZero Integer targetDurationSeconds
    ) {
    }
}
