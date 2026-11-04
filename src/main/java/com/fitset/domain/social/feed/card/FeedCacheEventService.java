package com.fitset.domain.social.feed.card;

import com.fitset.domain.social.feed.FeedChangedEvent;
import com.fitset.domain.user.profile.UserProfileChangedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
@RequiredArgsConstructor
public class FeedCacheEventService {

    private final FeedCardRedisRepository feedCardRedisRepository;
    private final FeedAuthorRedisRepository feedAuthorRedisRepository;

    @TransactionalEventListener
    public void invalidateCards(FeedChangedEvent event) {
        feedCardRedisRepository.invalidateAll(event.feedIds());
    }

    @TransactionalEventListener
    public void invalidateAuthor(UserProfileChangedEvent event) {
        feedAuthorRedisRepository.invalidate(event.userId());
    }
}
