package com.fitset.exercise.dto;

import com.fitset.exercise.domain.Equipment;
import java.util.UUID;

public record EquipmentResponse(
        UUID id,
        String name,
        String description,
        String thumbnailUrl
) {

    public static EquipmentResponse from(Equipment equipment) {
        return new EquipmentResponse(
                equipment.id(),
                equipment.name(),
                equipment.description(),
                equipment.thumbnailUrl());
    }
}
