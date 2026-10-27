package com.fitset.admin.exercise.usecase.output;

import com.fitset.core.domain.exercise.EquipmentCategory;
import com.fitset.core.domain.exercise.MediaProperties;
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
