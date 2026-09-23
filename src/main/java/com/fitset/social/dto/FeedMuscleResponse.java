package com.fitset.social.dto;

import com.fitset.social.domain.FeedMuscle;
import java.util.List;
import java.util.UUID;

public record FeedMuscleResponse(
        UUID muscleId,
        String name
) {

    public static List<FeedMuscleResponse> ofAll(List<FeedMuscle> muscles) {
        return muscles.stream()
                .map(muscle -> new FeedMuscleResponse(muscle.getMuscleId(), muscle.getName()))
                .toList();
    }
}
