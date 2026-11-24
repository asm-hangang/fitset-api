package com.fitset.domain.social.feed.service;

import com.fitset.domain.social.feed.repository.FeedAuthorRedisRepository;
import com.fitset.domain.social.feed.repository.FeedCardRedisRepository;
import java.util.Collection;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FeedCacheEventService {

    private final FeedCardRedisRepository feedCardRedisRepository;
    private final FeedAuthorRedisRepository feedAuthorRedisRepository;

    public void invalidateCards(Collection<UUID> feedIds) {
        feedCardRedisRepository.invalidateAll(feedIds);
    }

    public void invalidateAuthor(UUID userId) {
        feedAuthorRedisRepository.invalidate(userId);
    }
}
