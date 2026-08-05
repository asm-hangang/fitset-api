package com.fitset.user.dto;

import com.fitset.user.domain.UserAvoidedMuscle;
import java.util.UUID;

public record AvoidedMuscleResponse(UUID muscleId, String name) {

    public static AvoidedMuscleResponse from(UserAvoidedMuscle avoidedMuscle) {
        return new AvoidedMuscleResponse(
                avoidedMuscle.getMuscle().getId(), avoidedMuscle.getMuscle().getName());
    }
}
