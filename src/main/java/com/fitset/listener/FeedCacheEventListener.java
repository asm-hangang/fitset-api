package com.fitset.listener;

import com.fitset.domain.social.feed.FeedChangedEvent;
import com.fitset.domain.social.feed.FeedService;
import com.fitset.domain.user.profile.UserProfileChangedEvent;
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
