package com.fitset.feed.dto;

import com.fitset.feed.domain.FeedMuscle;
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
