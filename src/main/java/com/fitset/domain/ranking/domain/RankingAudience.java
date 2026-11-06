package com.fitset.domain.ranking.domain;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public record RankingAudience(
        boolean restricted,
        Set<UUID> userIds
) {

    public static RankingAudience everyone() {
        return new RankingAudience(false, Set.of());
    }

    public static RankingAudience followingOf(UUID userId, Collection<UUID> followeeIds) {
        return new RankingAudience(true, Stream.concat(Stream.of(userId), followeeIds.stream())
                .collect(Collectors.toUnmodifiableSet()));
    }
}
