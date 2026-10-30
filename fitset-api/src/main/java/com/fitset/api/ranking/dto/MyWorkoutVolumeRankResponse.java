package com.fitset.api.ranking.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.jspecify.annotations.Nullable;

public record MyWorkoutVolumeRankResponse(
        @Nullable Integer rank,
        BigDecimal volume,
        int participantCount
) {

    private static final int VOLUME_SCALE = 2;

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
