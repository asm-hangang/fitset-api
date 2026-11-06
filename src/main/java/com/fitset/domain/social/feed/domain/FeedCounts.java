package com.fitset.domain.social.feed.domain;

import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import org.springframework.data.util.Streamable;

public record FeedCounts(List<FeedCount> values) implements Streamable<FeedCount> {

    public FeedCounts {
        values = List.copyOf(values);
    }

    public static FeedCounts valueOf(Streamable<FeedCount> counts) {
        return new FeedCounts(counts.toList());
    }

    @Override
    public Iterator<FeedCount> iterator() {
        return values.iterator();
    }

    public long countOf(UUID feedId) {
        return values.stream()
                .filter(count -> count.feedId().equals(feedId))
                .mapToLong(FeedCount::count)
                .findFirst()
                .orElse(0);
    }
}
