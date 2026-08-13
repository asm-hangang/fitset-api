package com.fitset.user.avoidedmuscle;

import com.fitset.exercise.muscle.Muscle;
import java.util.UUID;

public record AvoidedMuscleResponse(
        UUID muscleId,
        String name
) {

    public static AvoidedMuscleResponse from(Muscle muscle) {
        return new AvoidedMuscleResponse(muscle.getId(), muscle.getName());
    }
}
