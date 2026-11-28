package com.fitset.core.social.event;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public record FeedChangedEvent(
        Collection<UUID> feedIds
) {

    public static FeedChangedEvent of(UUID feedId) {
        return new FeedChangedEvent(List.of(feedId));
    }
}
