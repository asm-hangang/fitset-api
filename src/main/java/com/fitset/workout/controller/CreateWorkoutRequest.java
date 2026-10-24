package com.fitset.workout.controller;

import com.fitset.workout.usecase.CreateWorkoutUseCase;
import com.fitset.workout.usecase.CreateWorkoutUseCase.ExerciseInput;
import com.fitset.workout.usecase.CreateWorkoutUseCase.FeedInput;
import com.fitset.workout.usecase.CreateWorkoutUseCase.HeartRateInput;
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
        @NotEmpty @Valid List<ExerciseInput> exercises,
        @Valid HeartRateInput heartRate,
        @NotNull @Valid FeedInput feed
) {

    public CreateWorkoutUseCase.Input toInput(UUID loginUserId) {
        return new CreateWorkoutUseCase.Input(
                loginUserId, clientId, routineId, startedAt, endedAt, activeDuration, exercises, heartRate, feed);
    }
}
