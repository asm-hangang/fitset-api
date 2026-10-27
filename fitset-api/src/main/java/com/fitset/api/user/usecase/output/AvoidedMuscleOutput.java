package com.fitset.api.user.usecase.output;

import com.fitset.core.domain.exercise.MuscleCategory;
import java.util.UUID;

public record AvoidedMuscleOutput(
        UUID muscleId,
        String name
) {

    public static AvoidedMuscleOutput of(MuscleCategory muscle) {
        return new AvoidedMuscleOutput(muscle.getId(), muscle.getName());
    }
}
