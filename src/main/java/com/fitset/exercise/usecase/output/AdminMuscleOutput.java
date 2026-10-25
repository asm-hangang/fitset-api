package com.fitset.exercise.usecase.output;

import com.fitset.exercise.domain.MediaProperties;
import com.fitset.exercise.domain.MuscleCategory;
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
