package com.fitset.ranking.dto;

public record MyWorkoutDurationRankResponse(
        Integer rank,
        int duration,
        int participantCount
) {

    public static MyWorkoutDurationRankResponse of(int rank, long duration, int participantCount) {
        return new MyWorkoutDurationRankResponse(rank, (int) duration, participantCount);
    }

    public static MyWorkoutDurationRankResponse unranked(int participantCount) {
        return new MyWorkoutDurationRankResponse(null, 0, participantCount);
    }
}
