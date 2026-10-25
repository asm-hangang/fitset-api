package com.fitset.exercise.usecase.output;

import com.fitset.exercise.domain.EquipmentCategory;
import com.fitset.exercise.domain.MediaProperties;
import java.util.UUID;

public record EquipmentSummaryOutput(
        UUID id,
        String name,
        String thumbnailUrl
) {

    public static EquipmentSummaryOutput of(EquipmentCategory equipment, MediaProperties mediaProperties) {
        return new EquipmentSummaryOutput(equipment.getId(), equipment.getName(),
                mediaProperties.url(equipment.getThumbnailKey()));
    }
}
