package com.fitset.ranking.domain;

import java.math.BigDecimal;

public record MyVolumeRank(
        Integer rank,
        BigDecimal volume,
        int participantCount
) {

    public static MyVolumeRank unranked(int participantCount) {
        return new MyVolumeRank(null, BigDecimal.ZERO, participantCount);
    }
}
