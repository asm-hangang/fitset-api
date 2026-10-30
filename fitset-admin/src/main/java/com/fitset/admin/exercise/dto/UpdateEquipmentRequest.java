package com.fitset.admin.exercise.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateEquipmentRequest(
        @NotBlank String name,
        @NotBlank String description
) {
}
