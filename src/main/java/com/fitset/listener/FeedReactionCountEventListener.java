package com.fitset.listener;

import com.fitset.domain.social.feed.reaction.FeedReactionChangedEvent;
import com.fitset.domain.social.feed.reaction.FeedReactionCountsFlushedEvent;
import com.fitset.domain.social.feed.reaction.FeedReactionCountService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class FeedReactionCountEventListener {

    private final FeedReactionCountService feedReactionCountService;

    @TransactionalEventListener
    public void addDelta(FeedReactionChangedEvent event) {
        feedReactionCountService.addDelta(event.feedId(), event.reaction(), event.delta());
    }

    @TransactionalEventListener
    public void finishFlush(FeedReactionCountsFlushedEvent event) {
        feedReactionCountService.finishFlush(event.lockToken());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_ROLLBACK)
    public void releaseFlushLock(FeedReactionCountsFlushedEvent event) {
        feedReactionCountService.releaseFlushLock(event.lockToken());
    }
}
