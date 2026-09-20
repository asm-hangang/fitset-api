package com.fitset.exercise.dto;

import com.fitset.exercise._config.MediaProperties;
import com.fitset.exercise.domain.Muscle;
import java.util.List;
import java.util.UUID;

public record MuscleResponse(
        UUID id,
        String name,
        String description,
        String thumbnailUrl
) {

    public static List<MuscleResponse> ofAll(List<Muscle> muscles, MediaProperties mediaProperties) {
        return muscles.stream().map(muscle -> of(muscle, mediaProperties)).toList();
    }

    public static MuscleResponse of(Muscle muscle, MediaProperties mediaProperties) {
        return new MuscleResponse(muscle.getId(), muscle.getName(), muscle.getDescription(),
                mediaProperties.url(muscle.getThumbnailKey()));
    }
}
