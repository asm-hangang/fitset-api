package com.fitset.api.workout.controller.dto;

import com.fitset.api.workout.usecase.UpdateWorkoutUseCase;
import com.fitset.api.workout.usecase.input.ExerciseInput;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record UpdateWorkoutRequest(
        UUID routineId,
        @NotNull Instant startedAt,
        @NotNull Instant endedAt,
        @NotNull Integer activeDuration,
        @NotEmpty @Valid List<ExerciseInput> exercises
) {

    public UpdateWorkoutUseCase.Input toInput(UUID loginUserId, UUID workoutId) {
        return new UpdateWorkoutUseCase.Input(
                loginUserId, workoutId, routineId, startedAt, endedAt, activeDuration, exercises);
    }
}
