package com.fitset.api.routine.controller.dto;

import com.fitset.api.routine.UpdateRoutineUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record UpdateRoutineRequest(
        @NotBlank String name,
        @Nullable Boolean isAiGenerated,
        @NotEmpty @Valid List<UpdateRoutineUseCase.Input.@NotNull Exercise> exercises
) {

    public UpdateRoutineUseCase.Input toInput(UUID loginUserId, UUID routineId) {
        return new UpdateRoutineUseCase.Input(
                loginUserId, routineId, name, Boolean.TRUE.equals(isAiGenerated), exercises);
    }
}
