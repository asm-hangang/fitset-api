package com.fitset.core.social.listener;

import com.fitset.core.social.event.FeedChangedEvent;
import com.fitset.core.social.service.FeedService;
import com.fitset.core.user.event.UserProfileChangedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class FeedCacheEventListener {

    private final FeedService feedService;

    @TransactionalEventListener
    public void invalidateCards(FeedChangedEvent event) {
        feedService.invalidateCards(event.feedIds());
    }

    @TransactionalEventListener
    public void invalidateAuthor(UserProfileChangedEvent event) {
        feedService.invalidateAuthor(event.userId());
    }
}
