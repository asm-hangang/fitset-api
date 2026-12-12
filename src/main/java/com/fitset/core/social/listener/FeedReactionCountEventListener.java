package com.fitset.core.social.listener;

import com.fitset.core.social.event.FeedReactionChangedEvent;
import com.fitset.core.social.service.FeedReactionCountService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class FeedReactionCountEventListener {

    private final FeedReactionCountService feedReactionCountService;

    @TransactionalEventListener
    public void addDelta(FeedReactionChangedEvent event) {
        feedReactionCountService.addDelta(event.feedId(), event.reaction(), event.delta());
    }
}
