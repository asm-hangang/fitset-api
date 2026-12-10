package com.fitset.core.social.domain;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public record HomeTimelineSlice(List<UUID> feedIds, Set<UUID> authorIds, boolean hasNext) {

    public HomeTimelineSlice {
        feedIds = List.copyOf(feedIds);
        authorIds = Set.copyOf(authorIds);
    }

    public boolean hasStaleAuthorIn(List<FeedCard> cards) {
        return cards.stream().anyMatch(card -> !authorIds.contains(card.userId()));
    }

    public List<FeedCard> cardsVisibleTo(UUID ownerId, List<FeedCard> cards) {
        return cards.stream()
                .filter(card -> card.isOnTimelineOf(ownerId, authorIds))
                .toList();
    }
}
