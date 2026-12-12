package com.fitset.core.social.domain;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

public record HomeTimelineSlice(List<UUID> feedIds, Set<UUID> authorIds, boolean hasNext) {

    public HomeTimelineSlice {
        feedIds = List.copyOf(feedIds);
        authorIds = Set.copyOf(authorIds);
    }

    public static HomeTimelineSlice ofExisting(
            List<UUID> feedIds, Collection<UUID> existingFeedIds, Collection<UUID> authorIds, boolean hasNext) {
        Set<UUID> existing = Set.copyOf(existingFeedIds);

        return new HomeTimelineSlice(
                feedIds.stream().filter(existing::contains).toList(), Set.copyOf(authorIds), hasNext);
    }

    public static List<UUID> authorIdsOf(UUID ownerId, List<UUID> followeeIds) {
        return Stream.concat(Stream.of(ownerId), followeeIds.stream()).toList();
    }

    public boolean hasStaleAuthorIn(FeedCards cards) {
        return cards.values().stream().anyMatch(card -> !authorIds.contains(card.userId()));
    }

    public FeedCards cardsVisibleTo(UUID ownerId, FeedCards cards) {
        return new FeedCards(cards.values().stream()
                .filter(card -> card.isOnTimelineOf(ownerId, authorIds))
                .toList());
    }
}
