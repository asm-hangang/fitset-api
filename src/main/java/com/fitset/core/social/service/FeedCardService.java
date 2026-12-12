package com.fitset.core.social.service;

import com.fitset.core.social.domain.FeedCards;
import com.fitset.core.social.repository.FeedCardRedisRepository;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FeedCardService {

    private final FeedCardRedisRepository feedCardRedisRepository;

    private final FeedCardQueryService feedCardQueryService;

    public FeedCards getCards(List<UUID> feedIds) {
        FeedCards cachedCards = new FeedCards(feedCardRedisRepository.findAllByFeedIdIn(feedIds));
        List<UUID> missingFeedIds = cachedCards.missingIdsAmong(feedIds);
        if (missingFeedIds.isEmpty()) {
            return cachedCards;
        }
        FeedCards builtCards = feedCardQueryService.buildFeedCards(missingFeedIds);
        feedCardRedisRepository.saveAllIfAbsent(builtCards.values());

        return cachedCards.mergedInOrderOf(feedIds, builtCards);
    }

    public void invalidateAll(Collection<UUID> feedIds) {
        feedCardRedisRepository.invalidateAll(feedIds);
    }
}
