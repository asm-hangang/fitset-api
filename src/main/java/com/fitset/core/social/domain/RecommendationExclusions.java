package com.fitset.core.social.domain;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public record RecommendationExclusions(Set<UUID> userIds) {

    public RecommendationExclusions {
        userIds = Set.copyOf(userIds);
    }

    public static RecommendationExclusions of(UUID userId, List<UUID> followeeIds, List<UUID> unreachableUserIds) {
        return new RecommendationExclusions(Stream.of(List.of(userId), followeeIds, unreachableUserIds)
                .flatMap(List::stream)
                .collect(Collectors.toSet()));
    }
}
