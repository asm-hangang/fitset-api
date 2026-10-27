package com.fitset.exercise.usecase.output;

import com.fitset.exercise.domain.EquipmentCategory;
import com.fitset.exercise.domain.MediaProperties;
import java.util.UUID;

public record EquipmentOutput(
        UUID id,
        String name,
        String description,
        String thumbnailUrl
) {

    public static EquipmentOutput of(EquipmentCategory equipment, MediaProperties mediaProperties) {
        return new EquipmentOutput(equipment.getId(), equipment.getName(), equipment.getDescription(),
                mediaProperties.url(equipment.getThumbnailKey()));
    }
}
