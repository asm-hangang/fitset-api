package com.fitset.workout.dto;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.workout.domain.Workout;
import com.fitset.workout.dto.CreateWorkoutRequest.InnerExerciseRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record UpdateWorkoutRequest(
        UUID routineId,
        @NotNull Instant startedAt,
        @NotNull Instant endedAt,
        @NotNull @PositiveOrZero Integer activeDuration,
        @NotEmpty @Size(max = 100) @Valid List<InnerExerciseRequest> exercises
) {

    public Set<UUID> exerciseIds() {
        return exercises.stream().map(InnerExerciseRequest::exerciseId).collect(toUnmodifiableSet());
    }

    public Workout toWorkout(UUID userId, UUID clientId) {
        return new CreateWorkoutRequest(clientId, routineId, startedAt, endedAt, activeDuration, exercises, null, null)
                .toWorkout(userId);
    }
}
