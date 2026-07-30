package com.fitset.exercise.dto;

import com.fitset.exercise.domain.Muscle;
import java.util.UUID;

public record MuscleRef(UUID id, String name) {

    public static MuscleRef from(Muscle muscle) {
        return new MuscleRef(muscle.getId(), muscle.getName());
    }
}
