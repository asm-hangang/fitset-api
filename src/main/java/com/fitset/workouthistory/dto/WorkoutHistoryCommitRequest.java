package com.fitset.workouthistory.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record WorkoutHistoryCommitRequest(
        UUID routineId,
        @NotNull Instant startedAt,
        @NotNull Instant endedAt,
        @NotNull @PositiveOrZero Integer activeDurationSeconds,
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
            @PositiveOrZero BigDecimal weight,
            @PositiveOrZero Integer reps,
            @PositiveOrZero Integer durationSeconds,
            @PositiveOrZero Integer restSeconds
    ) {
    }
}
