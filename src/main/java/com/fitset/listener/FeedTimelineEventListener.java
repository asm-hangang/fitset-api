package com.fitset.listener;

import com.fitset.domain.social.feed.domain.FeedCreatedEvent;
import com.fitset.domain.social.feed.service.FeedTimelineEventService;
import com.fitset.domain.social.follow.FollowedEvent;
import com.fitset.domain.social.follow.UnfollowedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class FeedTimelineEventListener {

    private final FeedTimelineEventService feedTimelineEventService;

    @Async
    @TransactionalEventListener
    public void relayFanOut(FeedCreatedEvent event) {
        feedTimelineEventService.relayFanOut(event.feedId());
    }

    @TransactionalEventListener
    public void resetFollowerTimeline(FollowedEvent event) {
        feedTimelineEventService.resetFollowerTimeline(event.follow().getFollowerId());
    }

    @TransactionalEventListener
    public void resetFollowerTimeline(UnfollowedEvent event) {
        feedTimelineEventService.resetFollowerTimeline(event.followerId());
    }
}
