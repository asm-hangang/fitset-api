package com.fitset.user.dto;

import com.fitset.exercise.domain.Muscle;
import java.util.List;
import java.util.UUID;

public record AvoidedMuscleResponse(
        UUID muscleId,
        String name
) {

    public static List<AvoidedMuscleResponse> ofAll(List<Muscle> muscles) {
        return muscles.stream()
                .map(muscle -> new AvoidedMuscleResponse(muscle.getId(), muscle.getName()))
                .toList();
    }
}
