package com.fitset.core.social.domain;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

public record FeedReactionCounts(Map<UUID, FeedReactionCount> countByFeedId) {

    public FeedReactionCounts {
        countByFeedId = Map.copyOf(countByFeedId);
    }

    public static FeedReactionCounts of(List<FeedReactionCount> cached, List<FeedReactionCount> persisted) {
        return new FeedReactionCounts(Stream.concat(cached.stream(), persisted.stream())
                .collect(toMap(FeedReactionCount::feedId, identity())));
    }

    public List<UUID> missingFeedIdsAmong(List<UUID> feedIds) {
        return feedIds.stream()
                .filter(feedId -> !countByFeedId.containsKey(feedId))
                .toList();
    }

    public FeedReactionCounts mergedWith(List<FeedReactionCount> others) {
        return of(List.copyOf(countByFeedId.values()), others);
    }

    public long likeCountOf(UUID feedId) {
        FeedReactionCount count = countByFeedId.get(feedId);
        return count == null ? 0 : Math.max(count.likeCount(), 0);
    }

    public long commentCountOf(UUID feedId) {
        FeedReactionCount count = countByFeedId.get(feedId);
        return count == null ? 0 : Math.max(count.commentCount(), 0);
    }
}
