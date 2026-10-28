package com.fitset.core.domain.social.follow;

import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import org.springframework.data.util.Streamable;

public record FollowerCounts(List<FollowerCount> values) implements Streamable<FollowerCount> {

    public FollowerCounts {
        values = List.copyOf(values);
    }

    public static FollowerCounts valueOf(Streamable<FollowerCount> counts) {
        return new FollowerCounts(counts.toList());
    }

    @Override
    public Iterator<FollowerCount> iterator() {
        return values.iterator();
    }

    public long countOf(UUID userId) {
        return values.stream()
                .filter(count -> count.userId().equals(userId))
                .mapToLong(FollowerCount::count)
                .findFirst()
                .orElse(0);
    }
}
