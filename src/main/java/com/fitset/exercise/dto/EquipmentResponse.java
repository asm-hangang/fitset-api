package com.fitset.exercise.dto;

import com.fitset.exercise._config.MediaProperties;
import com.fitset.exercise.domain.Equipment;
import java.util.List;
import java.util.UUID;

public record EquipmentResponse(
        UUID id,
        String name,
        String description,
        String thumbnailUrl
) {

    public static List<EquipmentResponse> ofAll(
            List<Equipment> equipments,
            MediaProperties mediaProperties
    ) {
        return equipments.stream().map(equipment -> of(equipment, mediaProperties)).toList();
    }

    public static EquipmentResponse of(Equipment equipment, MediaProperties mediaProperties) {
        return new EquipmentResponse(equipment.getId(), equipment.getName(), equipment.getDescription(),
                mediaProperties.url(equipment.getThumbnailKey()));
    }
}
