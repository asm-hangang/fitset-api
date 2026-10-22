package com.fitset.social.dto;

import com.fitset.exercise.domain.Muscle;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record FeedMuscleResponse(
        UUID muscleId,
        String name,
        int activation
) {

    public static List<FeedMuscleResponse> ofAll(List<Muscle> muscles, Map<UUID, Integer> activationByMuscleId) {
        return muscles.stream()
                .map(muscle -> new FeedMuscleResponse(
                        muscle.getId(), muscle.getName(), activationByMuscleId.get(muscle.getId())))
                .toList();
    }
}
