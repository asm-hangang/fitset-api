package com.fitset.admin.exercise.usecase.output;

import com.fitset.core.domain.exercise.MediaProperties;
import com.fitset.core.domain.exercise.MuscleCategory;
import java.util.UUID;

public record AdminMuscleOutput(
        UUID id,
        String name,
        String description,
        int recoveryHalfLifeHours,
        String thumbnailUrl
) {

    public static AdminMuscleOutput of(MuscleCategory muscle, MediaProperties mediaProperties) {
        return new AdminMuscleOutput(muscle.getId(), muscle.getName(), muscle.getDescription(),
                muscle.getRecoveryHalfLifeHours(), mediaProperties.url(muscle.getThumbnailKey()));
    }
}
