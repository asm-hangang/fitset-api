package com.fitset.exercise.dto;

import com.fitset.exercise.MediaUrlFactory;
import com.fitset.exercise.domain.Muscle;
import java.util.UUID;

public record MuscleResponse(UUID id, String name, String thumbnailUrl) {

    public static MuscleResponse from(Muscle muscle, MediaUrlFactory mediaUrlFactory) {
        return new MuscleResponse(muscle.getId(), muscle.getName(), mediaUrlFactory.muscleThumbnailUrl(muscle.getSlug()));
    }
}
