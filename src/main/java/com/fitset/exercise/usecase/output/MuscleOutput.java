package com.fitset.exercise.usecase.output;

import com.fitset.exercise.domain.MediaProperties;
import com.fitset.exercise.domain.MuscleCategory;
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
