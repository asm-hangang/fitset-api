package com.fitset.core.social.listener;

import com.fitset.core.social.event.FeedChangedEvent;
import com.fitset.core.social.facade.FeedFacade;
import com.fitset.core.user.event.UserProfileChangedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class FeedCacheEventListener {

    private final FeedFacade feedFacade;

    @TransactionalEventListener
    public void invalidateCards(FeedChangedEvent event) {
        feedFacade.invalidateCards(event.feedIds());
    }

    @TransactionalEventListener
    public void invalidateAuthor(UserProfileChangedEvent event) {
        feedFacade.invalidateAuthor(event.userId());
    }
}
