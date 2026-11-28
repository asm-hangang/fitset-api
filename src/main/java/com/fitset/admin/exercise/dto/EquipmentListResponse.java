package com.fitset.admin.exercise.dto;

import com.fitset.core.exercise.domain.EquipmentCategory;
import com.fitset.global.infra.media.MediaProperties;
import java.util.List;
import java.util.UUID;

public record EquipmentListResponse(
        List<EquipmentResponse> items
) {

    public record EquipmentResponse(
            UUID id,
            String name,
            String description,
            String thumbnailUrl
    ) {
    }

    public static EquipmentListResponse of(List<EquipmentCategory> equipments, MediaProperties mediaProperties) {
        return new EquipmentListResponse(equipments.stream()
                .map(equipment -> new EquipmentResponse(
                        equipment.getId(),
                        equipment.getName(),
                        equipment.getDescription(),
                        mediaProperties.url(equipment.getThumbnailKey())))
                .toList());
    }
}
