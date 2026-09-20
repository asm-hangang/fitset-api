package com.fitset.ranking.domain;

import java.math.BigDecimal;

public record MyVolumeRank(
        Integer rank,
        BigDecimal volume,
        int participantCount
) {

    // 기간 안에 중량 기록이 없으면 줄에 서지 못한다. 그래도 전체 참가자 수는 보여 줄 값이라 함께 남긴다.
    public static MyVolumeRank unranked(int participantCount) {
        return new MyVolumeRank(null, BigDecimal.ZERO, participantCount);
    }
}
