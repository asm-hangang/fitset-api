package com.fitset.api.workout.controller.dto;

import com.fitset.api.workout.usecase.CreateWorkoutUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CreateWorkoutRequest(
        @NotNull UUID clientId,
        UUID routineId,
        @NotNull Instant startedAt,
        @NotNull Instant endedAt,
        @NotNull Integer activeDuration,
        @NotEmpty @Valid List<CreateWorkoutUseCase.Input.Exercise> exercises,
        @Valid CreateWorkoutUseCase.Input.HeartRate heartRate,
        @NotNull @Valid CreateWorkoutUseCase.Input.Feed feed
) {

    public CreateWorkoutUseCase.Input toInput(UUID loginUserId) {
        return new CreateWorkoutUseCase.Input(
                loginUserId, clientId, routineId, startedAt, endedAt, activeDuration, exercises, heartRate, feed);
    }
}
