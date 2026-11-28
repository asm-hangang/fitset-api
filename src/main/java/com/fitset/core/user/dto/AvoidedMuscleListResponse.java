package com.fitset.core.user.dto;

import com.fitset.core.exercise.domain.MuscleCategory;
import java.util.List;
import java.util.UUID;

public record AvoidedMuscleListResponse(
        List<MuscleResponse> items
) {

    public record MuscleResponse(
            UUID muscleId,
            String name
    ) {
    }

    public static AvoidedMuscleListResponse from(List<MuscleCategory> muscles) {
        return new AvoidedMuscleListResponse(
                muscles.stream().map(muscle -> new MuscleResponse(muscle.getId(), muscle.getName())).toList());
    }
}
