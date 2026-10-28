package com.fitset.api.routine.controller.dto;

import com.fitset.api.routine.CreateRoutineUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record CreateRoutineRequest(
        @NotNull UUID clientId,
        @NotBlank String name,
        @Nullable Boolean isAiGenerated,
        @NotEmpty @Valid List<CreateRoutineUseCase.Input.@NotNull Exercise> exercises
) {

    public CreateRoutineUseCase.Input toInput(UUID loginUserId) {
        return new CreateRoutineUseCase.Input(
                loginUserId, clientId, name, Boolean.TRUE.equals(isAiGenerated), exercises);
    }
}
