package com.fitset.core.social.service;

import com.fitset.core.social.domain.FeedCard;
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

    public List<FeedCard> findCached(List<UUID> feedIds) {
        return feedCardRedisRepository.findAllByFeedIdIn(feedIds);
    }

    public void cacheIfAbsent(List<FeedCard> cards) {
        feedCardRedisRepository.saveAllIfAbsent(cards);
    }

    public void invalidateAll(Collection<UUID> feedIds) {
        feedCardRedisRepository.invalidateAll(feedIds);
    }
}
