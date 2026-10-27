package com.fitset.api.routine.controller.dto;

import com.fitset.api.routine.usecase.UpdateRoutineUseCase;
import com.fitset.api.routine.usecase.input.ExerciseInput;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import java.util.UUID;

public record UpdateRoutineRequest(
        @NotBlank String name,
        Boolean isAiGenerated,
        @NotEmpty @Valid List<ExerciseInput> exercises
) {

    public UpdateRoutineUseCase.Input toInput(UUID loginUserId, UUID routineId) {
        return new UpdateRoutineUseCase.Input(
                loginUserId, routineId, name, Boolean.TRUE.equals(isAiGenerated), exercises);
    }
}
