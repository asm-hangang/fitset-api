package com.fitset.core.ranking.domain;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.jspecify.annotations.Nullable;

public record RankingStanding(@Nullable Long score, int rank, int participantCount) {

    public static RankingStanding ranked(long score, int rank, int participantCount) {
        return new RankingStanding(score, rank, participantCount);
    }

    public static RankingStanding behind(int aheadCount, long score, int participantCount) {
        return ranked(score, aheadCount + 1, participantCount);
    }

    public static RankingStanding unranked(int participantCount) {
        return new RankingStanding(null, 0, participantCount);
    }

    public static RankingStanding of(List<RankingEntry> rankedEntries, UUID userId) {
        return IntStream.range(0, rankedEntries.size())
                .filter(index -> rankedEntries.get(index).userId().equals(userId))
                .mapToObj(index -> behind(index, rankedEntries.get(index).score(), rankedEntries.size()))
                .findFirst()
                .orElseGet(() -> unranked(rankedEntries.size()));
    }
}
