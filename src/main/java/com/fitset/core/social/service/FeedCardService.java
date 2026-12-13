package com.fitset.core.social.service;

import com.fitset.core.social.cache.RedisFeedCardCache;
import com.fitset.core.social.domain.FeedCard;
import com.fitset.core.social.domain.FeedCards;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FeedCardService {

    private final RedisFeedCardCache redisFeedCardCache;

    private final FeedCardQueryService feedCardQueryService;

    public Optional<FeedCard> findCard(UUID feedId) {
        return getCards(List.of(feedId)).findById(feedId);
    }

    public FeedCards getCards(List<UUID> feedIds) {
        FeedCards cachedCards = new FeedCards(redisFeedCardCache.findAllByFeedIdIn(feedIds));
        List<UUID> missingFeedIds = cachedCards.missingIdsAmong(feedIds);
        if (missingFeedIds.isEmpty()) {
            return cachedCards;
        }
        FeedCards builtCards = feedCardQueryService.buildFeedCards(missingFeedIds);
        redisFeedCardCache.saveAllIfAbsent(builtCards.values());

        return cachedCards.mergedInOrderOf(feedIds, builtCards);
    }

    public void invalidateAll(Collection<UUID> feedIds) {
        redisFeedCardCache.invalidateAll(feedIds);
    }
}
