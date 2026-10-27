package com.fitset.api.routine.controller.dto;

import com.fitset.api.routine.usecase.CreateRoutineUseCase;
import com.fitset.api.routine.usecase.input.ExerciseInput;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record CreateRoutineRequest(
        @NotNull UUID clientId,
        @NotBlank String name,
        Boolean isAiGenerated,
        @NotEmpty @Valid List<ExerciseInput> exercises
) {

    public CreateRoutineUseCase.Input toInput(UUID loginUserId) {
        return new CreateRoutineUseCase.Input(
                loginUserId, clientId, name, Boolean.TRUE.equals(isAiGenerated), exercises);
    }
}
