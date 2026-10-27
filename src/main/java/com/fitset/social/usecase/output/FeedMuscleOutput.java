package com.fitset.social.usecase.output;

import com.fitset.exercise.domain.MuscleCategory;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record FeedMuscleOutput(
        UUID muscleId,
        String name,
        int activation
) {

    public static List<FeedMuscleOutput> ofAll(List<MuscleCategory> muscles, Map<UUID, Integer> activationByMuscleId) {
        return muscles.stream()
                .map(muscle -> new FeedMuscleOutput(muscle.getId(), muscle.getName(), activationByMuscleId.get(muscle.getId())))
                .toList();
    }
}
