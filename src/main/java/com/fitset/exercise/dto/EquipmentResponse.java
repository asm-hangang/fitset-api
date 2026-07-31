package com.fitset.exercise.dto;

import com.fitset.exercise.MediaUrlFactory;
import com.fitset.exercise.domain.Equipment;
import java.util.UUID;

public record EquipmentResponse(UUID id, String name, String thumbnailUrl) {

    public static EquipmentResponse from(Equipment equipment, MediaUrlFactory mediaUrlFactory) {
        return new EquipmentResponse(
                equipment.getId(), equipment.getName(), mediaUrlFactory.equipmentThumbnailUrl(equipment.getSlug()));
    }
}
