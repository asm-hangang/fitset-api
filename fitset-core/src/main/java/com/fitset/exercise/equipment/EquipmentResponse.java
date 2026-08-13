package com.fitset.exercise.equipment;

import java.util.UUID;

public record EquipmentResponse(
        UUID id,
        String name,
        String thumbnailUrl
) {

    public static EquipmentResponse from(Equipment equipment, String thumbnailUrl) {
        return new EquipmentResponse(
                equipment.getId(),
                equipment.getName(),
                thumbnailUrl);
    }
}
