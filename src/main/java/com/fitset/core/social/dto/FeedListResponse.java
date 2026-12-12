package com.fitset.core.social.dto;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.social.domain.FeedAuthor;
import com.fitset.core.social.domain.FeedCard;
import com.fitset.core.social.domain.FeedReactionCounts;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public record FeedListResponse(List<FeedResponse> items, boolean hasNext) {

    public static FeedListResponse of(
            UUID viewerId,
            List<FeedCard> cards,
            List<FeedAuthor> authors,
            FeedReactionCounts reactionCounts,
            List<UUID> likedFeedIds,
            boolean hasNext) {
        Map<UUID, FeedAuthor> authorByUserId = authors.stream().collect(toMap(FeedAuthor::userId, identity()));
        Set<UUID> likedFeedIdSet = Set.copyOf(likedFeedIds);

        return new FeedListResponse(
                cards.stream()
                        .filter(card -> authorByUserId.containsKey(card.userId()))
                        .map(card -> FeedResponse.of(
                                viewerId,
                                card,
                                requireNonNull(authorByUserId.get(card.userId())),
                                reactionCounts,
                                likedFeedIdSet.contains(card.feedId())))
                        .toList(),
                hasNext);
    }
}
