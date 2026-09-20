package com.fitset.ranking.dto;

import com.fitset.ranking.domain.MyVolumeRank;
import java.math.BigDecimal;
import java.math.RoundingMode;

public record MyWorkoutVolumeRankResponse(
        Integer rank,
        BigDecimal volume,
        int participantCount
) {

    private static final int VOLUME_SCALE = 2;

    public static MyWorkoutVolumeRankResponse of(MyVolumeRank myVolumeRank) {
        return new MyWorkoutVolumeRankResponse(
                myVolumeRank.rank(),
                myVolumeRank.volume().setScale(VOLUME_SCALE, RoundingMode.HALF_UP),
                myVolumeRank.participantCount());
    }
}
