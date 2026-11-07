package com.fitset.domain.social.feed.service;

import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.domain.FeedCreatedEvent;
import com.fitset.domain.social.feed.domain.FeedFanOutOutbox;
import com.fitset.domain.social.feed.domain.TimelineEntry;
import com.fitset.domain.social.feed.repository.FeedFanOutOutboxRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.social.feed.repository.FeedTimelineRedisRepository;
import com.fitset.domain.social.follow.FollowRepository;
import com.fitset.domain.social.follow.FollowedEvent;
import com.fitset.domain.social.follow.UnfollowedEvent;
import com.fitset.global.infra.sqs.FeedFanOutQueue;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class FeedTimelineEventService {

    private static final Duration RELAY_DELAY = Duration.ofSeconds(10);
    private static final int RELAY_BATCH_SIZE = 1000;

    private final FeedTimelineRedisRepository feedTimelineRedisRepository;
    private final FeedFanOutOutboxRepository feedFanOutOutboxRepository;
    private final FeedRepository feedRepository;
    private final FollowRepository followRepository;
    private final FeedFanOutQueue feedFanOutQueue;
    private final TransactionTemplate transactionTemplate;

    @Async
    @TransactionalEventListener
    public void relayFanOut(FeedCreatedEvent event) {
        publish(event.feedId());
        transactionTemplate.executeWithoutResult(status -> feedFanOutOutboxRepository.deleteByFeedId(event.feedId()));
    }

    public void relayLeftFanOuts() {
        List<FeedFanOutOutbox> leftOutboxes = feedFanOutOutboxRepository.findAllByCreatedAtBeforeOrderByCreatedAt(
                Instant.now().minus(RELAY_DELAY), PageRequest.of(0, RELAY_BATCH_SIZE));
        List<UUID> relayedIds = new ArrayList<>();
        try {
            leftOutboxes.forEach(outbox -> {
                publish(outbox.getFeedId());
                relayedIds.add(outbox.getId());
            });
        } finally {
            transactionTemplate.executeWithoutResult(status -> feedFanOutOutboxRepository.deleteAllByIdInBatch(relayedIds));
        }
    }

    public void fanOut(UUID feedId) {
        feedRepository.findById(feedId).ifPresent(feed -> feedTimelineRedisRepository.pushToAll(
                timelineOwnerIdsOf(feed), new TimelineEntry(feed.getId(), feed.getCreatedAt())));
    }

    @TransactionalEventListener
    public void resetFollowerTimeline(FollowedEvent event) {
        feedTimelineRedisRepository.deleteByUserId(event.follow().getFollowerId());
    }

    @TransactionalEventListener
    public void resetFollowerTimeline(UnfollowedEvent event) {
        feedTimelineRedisRepository.deleteByUserId(event.followerId());
    }

    private void publish(UUID feedId) {
        if (feedFanOutQueue.isEnabled()) {
            feedFanOutQueue.send(feedId);
            return;
        }
        fanOut(feedId);
    }

    private List<UUID> timelineOwnerIdsOf(Feed feed) {
        if (!feed.isVisibleToFollowers()) {
            return List.of(feed.getUserId());
        }
        List<UUID> followerIds = followRepository.findFollowerIdsByFolloweeId(feed.getUserId());
        return Stream.concat(Stream.of(feed.getUserId()), followerIds.stream()).toList();
    }
}
