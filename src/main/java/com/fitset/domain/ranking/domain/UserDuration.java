package com.fitset.domain.ranking.domain;

import java.util.UUID;

public record UserDuration(
        UUID userId,
        int duration
) {

    public static UserDuration from(RankingEntry entry) {
        return new UserDuration(entry.userId(), Math.toIntExact(entry.score()));
    }

    public RankingEntry toEntry() {
        return new RankingEntry(userId, duration);
    }
}
