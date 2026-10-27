package com.fitset.admin.exercise.usecase.output;

import com.fitset.core.domain.exercise.EquipmentCategory;
import com.fitset.core.domain.exercise.MediaProperties;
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
