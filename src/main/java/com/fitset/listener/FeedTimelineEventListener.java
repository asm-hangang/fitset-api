package com.fitset.listener;

import com.fitset.domain.social.feed.domain.FeedCreatedEvent;
import com.fitset.domain.social.feed.timeline.FeedTimelineService;
import com.fitset.domain.social.follow.FollowedEvent;
import com.fitset.domain.social.follow.UnfollowedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class FeedTimelineEventListener {

    private final FeedTimelineService feedTimelineService;

    @Async
    @TransactionalEventListener
    public void relayFanOut(FeedCreatedEvent event) {
        feedTimelineService.relayFanOut(event.feedId());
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
