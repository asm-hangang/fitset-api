package com.fitset.exercise.dto;

import com.fitset.exercise.domain.Equipment;
import java.util.UUID;

public record EquipmentResponse(
        UUID id,
        String name,
        String description,
        String thumbnailUrl
) {

    public static EquipmentResponse from(Equipment equipment, String thumbnailUrl) {
        return new EquipmentResponse(
                equipment.getId(),
                equipment.getName(),
                equipment.getDescription(),
                thumbnailUrl);
    }
}
