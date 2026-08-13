package com.fitset.exercise.muscle;

import com.fitset.exercise.MediaUrlFactory;
import java.util.UUID;

public record MuscleResponse(
        UUID id,
        String name,
        String thumbnailUrl
) {

    public static MuscleResponse from(Muscle muscle, MediaUrlFactory mediaUrlFactory) {
        return new MuscleResponse(muscle.getId(), muscle.getName(),
                mediaUrlFactory.muscleThumbnailUrl(muscle.getSlug()));
    }
}
