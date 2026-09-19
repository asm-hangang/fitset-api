package com.fitset.exercise.dto;

import com.fitset.exercise.domain.Muscle;
import java.util.UUID;

public record MuscleResponse(
        UUID id,
        String name,
        String description,
        String thumbnailUrl
) {

    public static MuscleResponse from(Muscle muscle) {
        return new MuscleResponse(muscle.id(), muscle.name(), muscle.description(), muscle.thumbnailUrl());
    }
}
