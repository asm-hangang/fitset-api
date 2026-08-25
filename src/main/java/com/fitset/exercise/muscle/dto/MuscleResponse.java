package com.fitset.exercise.muscle.dto;

import com.fitset.exercise.muscle.domain.Muscle;
import java.util.UUID;

public record MuscleResponse(
        UUID id,
        String name,
        String description,
        String thumbnailUrl
) {

    public static MuscleResponse from(Muscle muscle, String thumbnailUrl) {
        return new MuscleResponse(muscle.getId(), muscle.getName(), muscle.getDescription(), thumbnailUrl);
    }
}
