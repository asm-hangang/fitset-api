package com.fitset.core.ranking.dto;

import com.fitset.core.ranking.domain.RankingStanding;
import com.fitset.core.ranking.domain.UserVolume;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.jspecify.annotations.Nullable;

public record MyWorkoutVolumeRankResponse(
        @Nullable Integer rank,
        BigDecimal volume,
        int participantCount
) {

    private static final int VOLUME_SCALE = 2;

    public static MyWorkoutVolumeRankResponse from(RankingStanding standing) {
        Long score = standing.score();
        if (score == null) {
            return unranked(standing.participantCount());
        }
        return of(standing.rank(), UserVolume.volumeOf(score), standing.participantCount());
    }

    public static MyWorkoutVolumeRankResponse of(int rank, BigDecimal volume, int participantCount) {
        return new MyWorkoutVolumeRankResponse(rank, scaled(volume), participantCount);
    }

    public static MyWorkoutVolumeRankResponse unranked(int participantCount) {
        return new MyWorkoutVolumeRankResponse(null, scaled(BigDecimal.ZERO), participantCount);
    }

    private static BigDecimal scaled(BigDecimal volume) {
        return volume.setScale(VOLUME_SCALE, RoundingMode.HALF_UP);
    }
}
