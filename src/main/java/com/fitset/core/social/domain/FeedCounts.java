package com.fitset.core.social.domain;

import java.util.List;
import java.util.UUID;

public record FeedCounts(List<FeedCount> values) {

    public FeedCounts {
        values = List.copyOf(values);
    }

    public long countOf(UUID feedId) {
        return values.stream()
                .filter(count -> count.feedId().equals(feedId))
                .mapToLong(FeedCount::count)
                .findFirst()
                .orElse(0);
    }
}
