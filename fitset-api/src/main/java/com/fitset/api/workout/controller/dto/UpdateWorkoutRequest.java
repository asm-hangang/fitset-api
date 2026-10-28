package com.fitset.api.workout.controller.dto;

import com.fitset.api.workout.UpdateWorkoutUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record UpdateWorkoutRequest(
        @Nullable UUID routineId,
        @NotNull Instant startedAt,
        @NotNull Instant endedAt,
        @NotNull Integer activeDuration,
        @NotEmpty @Valid List<UpdateWorkoutUseCase.Input.@NotNull Exercise> exercises
) {

    public UpdateWorkoutUseCase.Input toInput(UUID loginUserId, UUID workoutId) {
        return new UpdateWorkoutUseCase.Input(
                loginUserId, workoutId, routineId, startedAt, endedAt, activeDuration, exercises);
    }
}
