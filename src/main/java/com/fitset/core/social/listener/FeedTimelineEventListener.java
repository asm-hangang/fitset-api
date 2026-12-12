package com.fitset.core.social.listener;

import com.fitset.core.social.event.FeedCreatedEvent;
import com.fitset.core.social.event.FollowedEvent;
import com.fitset.core.social.event.UnfollowedEvent;
import com.fitset.core.social.service.FeedTimelineService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class FeedTimelineEventListener {

    private final com.fitset.core.social.service.FeedFanOutService feedFanOutService;
    private final FeedTimelineService feedTimelineService;

    @Async
    @TransactionalEventListener
    public void relayFanOut(FeedCreatedEvent event) {
        feedFanOutService.relayFanOut(event.feedId());
    }

    @TransactionalEventListener
    public void resetFollowerTimeline(FollowedEvent event) {
        feedTimelineService.resetFollowerTimeline(event.follow().getFollowerId());
    }

    @TransactionalEventListener
    public void resetFollowerTimeline(UnfollowedEvent event) {
        feedTimelineService.resetFollowerTimeline(event.followerId());
    }
}
