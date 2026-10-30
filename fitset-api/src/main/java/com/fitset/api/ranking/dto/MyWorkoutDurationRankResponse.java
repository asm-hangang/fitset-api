package com.fitset.api.ranking.dto;

import org.jspecify.annotations.Nullable;

public record MyWorkoutDurationRankResponse(
        @Nullable Integer rank,
        int duration,
        int participantCount
) {

    public static MyWorkoutDurationRankResponse unranked(int participantCount) {
        return new MyWorkoutDurationRankResponse(null, 0, participantCount);
    }
}
