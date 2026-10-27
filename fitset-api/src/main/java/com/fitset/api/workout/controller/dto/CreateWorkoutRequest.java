package com.fitset.api.workout.controller.dto;

import com.fitset.api.workout.usecase.CreateWorkoutUseCase;
import com.fitset.api.workout.usecase.input.ExerciseInput;
import com.fitset.api.workout.usecase.input.FeedInput;
import com.fitset.api.workout.usecase.input.HeartRateInput;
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
