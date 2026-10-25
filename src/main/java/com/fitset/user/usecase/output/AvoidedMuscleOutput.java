package com.fitset.user.usecase.output;

import com.fitset.exercise.domain.MuscleCategory;
import java.util.UUID;

public record AvoidedMuscleOutput(
        UUID muscleId,
        String name
) {

    public static AvoidedMuscleOutput of(MuscleCategory muscle) {
        return new AvoidedMuscleOutput(muscle.getId(), muscle.getName());
    }
}
