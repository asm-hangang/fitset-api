package com.fitset.core.ranking.dto;

import com.fitset.core.ranking.domain.RankingStanding;
import org.jspecify.annotations.Nullable;

public record MyWorkoutDurationRankResponse(
        @Nullable Integer rank,
        int duration,
        int participantCount
) {

    public static MyWorkoutDurationRankResponse from(RankingStanding standing) {
        Long score = standing.score();
        if (score == null) {
            return unranked(standing.participantCount());
        }
        return new MyWorkoutDurationRankResponse(standing.rank(), Math.toIntExact(score), standing.participantCount());
    }

    public static MyWorkoutDurationRankResponse unranked(int participantCount) {
        return new MyWorkoutDurationRankResponse(null, 0, participantCount);
    }
}
