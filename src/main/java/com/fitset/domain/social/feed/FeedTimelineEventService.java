package com.fitset.domain.social.feed;

import com.fitset.domain.social.follow.FollowRepository;
import com.fitset.domain.social.follow.FollowedEvent;
import com.fitset.domain.social.follow.UnfollowedEvent;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
@RequiredArgsConstructor
public class FeedTimelineEventService {

    private final FeedTimelineRepository feedTimelineRepository;
    private final FeedRepository feedRepository;
    private final FollowRepository followRepository;

    @Async
    @TransactionalEventListener
    public void fanOut(FeedCreatedEvent event) {
        feedRepository.findById(event.feedId()).ifPresent(feed -> feedTimelineRepository.pushToAll(
                timelineOwnerIdsOf(feed), new TimelineEntry(feed.getId(), feed.getCreatedAt())));
    }

    @TransactionalEventListener
    public void resetFollowerTimeline(FollowedEvent event) {
        feedTimelineRepository.deleteByUserId(event.follow().getFollowerId());
    }

    @TransactionalEventListener
    public void resetFollowerTimeline(UnfollowedEvent event) {
        feedTimelineRepository.deleteByUserId(event.followerId());
    }

    private List<UUID> timelineOwnerIdsOf(Feed feed) {
        if (!feed.isVisibleToFollowers()) {
            return List.of(feed.getUserId());
        }
        List<UUID> followerIds = followRepository.findFollowerIdsByFolloweeId(feed.getUserId());
        return Stream.concat(Stream.of(feed.getUserId()), followerIds.stream()).toList();
    }
}
