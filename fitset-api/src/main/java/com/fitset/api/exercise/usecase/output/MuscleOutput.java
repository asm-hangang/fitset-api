package com.fitset.api.exercise.usecase.output;

import com.fitset.core.domain.exercise.MediaProperties;
import com.fitset.core.domain.exercise.MuscleCategory;
import java.util.UUID;

public record MuscleOutput(
        UUID id,
        String name,
        String description,
        String thumbnailUrl
) {

    public static MuscleOutput of(MuscleCategory muscle, MediaProperties mediaProperties) {
        return new MuscleOutput(muscle.getId(), muscle.getName(), muscle.getDescription(),
                mediaProperties.url(muscle.getThumbnailKey()));
    }
}
