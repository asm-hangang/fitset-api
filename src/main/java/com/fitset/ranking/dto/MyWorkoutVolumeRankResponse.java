package com.fitset.ranking.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record MyWorkoutVolumeRankResponse(
        Integer rank,
        BigDecimal volume,
        int participantCount
) {

    private static final int VOLUME_SCALE = 2;

    public static MyWorkoutVolumeRankResponse of(int rank, BigDecimal volume, int participantCount) {
        return new MyWorkoutVolumeRankResponse(
                rank, volume.setScale(VOLUME_SCALE, RoundingMode.HALF_UP), participantCount);
    }

    public static MyWorkoutVolumeRankResponse unranked(int participantCount) {
        return new MyWorkoutVolumeRankResponse(
                null, BigDecimal.ZERO.setScale(VOLUME_SCALE, RoundingMode.HALF_UP), participantCount);
    }
}
