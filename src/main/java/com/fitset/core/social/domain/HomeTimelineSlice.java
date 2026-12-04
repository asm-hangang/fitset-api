package com.fitset.core.social.domain;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public record HomeTimelineSlice(List<UUID> feedIds, Set<UUID> authorIds, boolean hasNext) {

    public HomeTimelineSlice {
        feedIds = List.copyOf(feedIds);
        authorIds = Set.copyOf(authorIds);
    }
}
