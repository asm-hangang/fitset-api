package com.fitset.social.dto;

import com.fitset.exercise.domain.Muscle;
import java.util.List;
import java.util.UUID;

public record FeedMuscleResponse(
        UUID muscleId,
        String name
) {

    public static List<FeedMuscleResponse> ofAll(List<Muscle> muscles) {
        return muscles.stream()
                .map(muscle -> new FeedMuscleResponse(muscle.getId(), muscle.getName()))
                .toList();
    }
}
