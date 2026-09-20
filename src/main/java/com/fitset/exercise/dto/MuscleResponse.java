package com.fitset.exercise.dto;

import com.fitset.exercise.component.MediaUrlFactory;
import com.fitset.exercise.domain.Muscle;
import java.util.List;
import java.util.UUID;

public record MuscleResponse(
        UUID id,
        String name,
        String description,
        String thumbnailUrl
) {

    public static List<MuscleResponse> ofAll(List<Muscle> muscles, MediaUrlFactory mediaUrlFactory) {
        return muscles.stream().map(muscle -> of(muscle, mediaUrlFactory)).toList();
    }

    public static MuscleResponse of(Muscle muscle, MediaUrlFactory mediaUrlFactory) {
        return new MuscleResponse(muscle.getId(), muscle.getName(), muscle.getDescription(),
                mediaUrlFactory.url(muscle.getThumbnailKey()));
    }
}
