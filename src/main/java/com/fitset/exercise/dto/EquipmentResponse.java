package com.fitset.exercise.dto;

import com.fitset.exercise.component.MediaUrlFactory;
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
            MediaUrlFactory mediaUrlFactory
    ) {
        return equipments.stream().map(equipment -> of(equipment, mediaUrlFactory)).toList();
    }

    public static EquipmentResponse of(Equipment equipment, MediaUrlFactory mediaUrlFactory) {
        return new EquipmentResponse(equipment.getId(), equipment.getName(), equipment.getDescription(),
                mediaUrlFactory.url(equipment.getThumbnailKey()));
    }
}
