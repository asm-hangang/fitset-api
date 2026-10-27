package com.fitset.admin.exercise.controller.dto;

import com.fitset.admin.exercise.usecase.AdminUpdateEquipmentUseCase;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public record UpdateEquipmentRequest(
        @NotBlank String name,
        @NotBlank String description
) {

    public AdminUpdateEquipmentUseCase.Input toInput(UUID equipmentId) {
        return new AdminUpdateEquipmentUseCase.Input(equipmentId, name, description);
    }
}
