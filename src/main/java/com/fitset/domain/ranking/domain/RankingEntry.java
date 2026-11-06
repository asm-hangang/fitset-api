package com.fitset.domain.ranking.domain;

import java.util.Comparator;
import java.util.UUID;

public record RankingEntry(
        UUID userId,
        long score
) {

    public static final Comparator<RankingEntry> RANK_ORDER = Comparator.comparingLong(RankingEntry::score).reversed()
            .thenComparing(entry -> entry.userId().toString());
}
