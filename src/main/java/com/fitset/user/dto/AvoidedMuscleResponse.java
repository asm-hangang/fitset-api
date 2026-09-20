package com.fitset.user.dto;

import com.fitset.exercise.entity.MuscleEntity;
import java.util.List;
import java.util.UUID;

public record AvoidedMuscleResponse(
        UUID muscleId,
        String name
) {

    public static List<AvoidedMuscleResponse> ofAll(List<MuscleEntity> muscles) {
        return muscles.stream()
                .map(muscle -> new AvoidedMuscleResponse(muscle.getId(), muscle.getName()))
                .toList();
    }
}
