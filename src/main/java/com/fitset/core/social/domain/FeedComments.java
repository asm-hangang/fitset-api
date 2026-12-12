package com.fitset.core.social.domain;

import static java.util.stream.Collectors.toUnmodifiableSet;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

public record FeedComments(List<FeedComment> values) {

    public FeedComments {
        values = List.copyOf(values);
    }

    public Set<UUID> authorIds() {
        return values.stream().map(FeedComment::getUserId).collect(toUnmodifiableSet());
    }

    public Set<UUID> participantIdsOf(Feed feed) {
        return Stream.concat(Stream.of(feed.getUserId()), values.stream().map(FeedComment::getUserId))
                .collect(toUnmodifiableSet());
    }

    public List<UUID> feedIds() {
        return values.stream().map(FeedComment::getFeedId).distinct().toList();
    }
}
