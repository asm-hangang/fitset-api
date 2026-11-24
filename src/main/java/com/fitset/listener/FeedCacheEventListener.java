package com.fitset.listener;

import com.fitset.domain.social.feed.domain.FeedChangedEvent;
import com.fitset.domain.social.feed.service.FeedCacheEventService;
import com.fitset.domain.user.profile.UserProfileChangedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class FeedCacheEventListener {

    private final FeedCacheEventService feedCacheEventService;

    @TransactionalEventListener
    public void invalidateCards(FeedChangedEvent event) {
        feedCacheEventService.invalidateCards(event.feedIds());
    }

    @TransactionalEventListener
    public void invalidateAuthor(UserProfileChangedEvent event) {
        feedCacheEventService.invalidateAuthor(event.userId());
    }
}
