package com.fitset.admin.exercise.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpdateMuscleRequest(
        @NotBlank String name,
        @NotBlank String description,
        @NotNull Integer recoveryHalfLifeHours
) {
}
