package com.fitset.exercise.muscle;

import java.util.UUID;

public record MuscleResponse(
        UUID id,
        String name,
        String thumbnailUrl
) {

    public static MuscleResponse from(Muscle muscle, String thumbnailUrl) {
        return new MuscleResponse(muscle.getId(), muscle.getName(), thumbnailUrl);
    }
}
