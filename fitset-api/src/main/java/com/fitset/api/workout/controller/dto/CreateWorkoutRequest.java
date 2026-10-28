package com.fitset.api.workout.controller.dto;

import com.fitset.api.workout.CreateWorkoutUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record CreateWorkoutRequest(
        @NotNull UUID clientId,
        @Nullable UUID routineId,
        @NotNull Instant startedAt,
        @NotNull Instant endedAt,
        @NotNull Integer activeDuration,
        @NotEmpty @Valid List<CreateWorkoutUseCase.Input.@NotNull Exercise> exercises,
        @Valid CreateWorkoutUseCase.Input.@Nullable HeartRate heartRate,
        @NotNull @Valid CreateWorkoutUseCase.Input.Feed feed
) {

    public CreateWorkoutUseCase.Input toInput(UUID loginUserId) {
        return new CreateWorkoutUseCase.Input(
                loginUserId, clientId, routineId, startedAt, endedAt, activeDuration, exercises, heartRate, feed);
    }
}
