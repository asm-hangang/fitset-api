package com.fitset.domain.ranking.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

public record UserVolume(
        UUID userId,
        BigDecimal volume
) {

    private static final int SCALE = 2;

    public static UserVolume from(RankingEntry entry) {
        return new UserVolume(entry.userId(), volumeOf(entry.score()));
    }

    public static BigDecimal volumeOf(long score) {
        return BigDecimal.valueOf(score, SCALE);
    }

    public static long scoreOf(BigDecimal volume) {
        return volume.setScale(SCALE, RoundingMode.HALF_UP).unscaledValue().longValueExact();
    }

    public RankingEntry toEntry() {
        return new RankingEntry(userId, scoreOf(volume));
    }
}
