package com.fitset.api.admin.controller.dto;

import com.fitset.api.exercise.usecase.AdminUpdateMuscleUseCase;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record UpdateMuscleRequest(
        @NotBlank String name,
        @NotBlank String description,
        @NotNull Integer recoveryHalfLifeHours
) {

    public AdminUpdateMuscleUseCase.Input toInput(UUID muscleId) {
        return new AdminUpdateMuscleUseCase.Input(muscleId, name, description, recoveryHalfLifeHours);
    }
}
