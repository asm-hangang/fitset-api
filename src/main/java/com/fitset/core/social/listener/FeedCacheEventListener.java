package com.fitset.core.social.listener;

import com.fitset.core.social.event.FeedChangedEvent;
import com.fitset.core.social.service.FeedAuthorService;
import com.fitset.core.social.service.FeedCardService;
import com.fitset.core.user.event.UserProfileChangedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class FeedCacheEventListener {

    private final FeedCardService feedCardService;
    private final FeedAuthorService feedAuthorService;

    @TransactionalEventListener
    public void invalidateCards(FeedChangedEvent event) {
        feedCardService.invalidateAll(event.feedIds());
    }

    @TransactionalEventListener
    public void invalidateAuthor(UserProfileChangedEvent event) {
        feedAuthorService.invalidate(event.userId());
    }
}
