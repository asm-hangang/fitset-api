package com.fitset.core.social.service;

import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedFanOutOutbox;
import com.fitset.core.social.domain.TimelineEntry;
import com.fitset.core.social.infra.FeedFanOutQueue;
import com.fitset.core.social.repository.FeedFanOutOutboxRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.social.repository.FeedTimelineRedisRepository;
import com.fitset.core.social.repository.FollowRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class FeedTimelineService {

    private static final Duration RELAY_DELAY = Duration.ofSeconds(10);
    private static final int RELAY_BATCH_SIZE = 1000;

    private final FeedTimelineRedisRepository feedTimelineRedisRepository;
    private final FeedFanOutOutboxRepository feedFanOutOutboxRepository;
    private final FeedRepository feedRepository;
    private final FollowRepository followRepository;
    private final FeedFanOutQueue feedFanOutQueue;
    private final TransactionTemplate transactionTemplate;

    public void relayFanOut(UUID feedId) {
        publish(feedId);
        transactionTemplate.executeWithoutResult(status -> feedFanOutOutboxRepository.deleteByFeedId(feedId));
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
            transactionTemplate.executeWithoutResult(
                    status -> feedFanOutOutboxRepository.deleteAllByIdInBatch(relayedIds));
        }
    }

    public void fanOut(UUID feedId) {
        feedRepository
                .findById(feedId)
                .ifPresent(feed -> feedTimelineRedisRepository.pushToAll(
                        timelineOwnerIdsOf(feed), new TimelineEntry(feed.getId(), feed.getCreatedAt())));
    }

    public void resetFollowerTimeline(UUID followerId) {
        feedTimelineRedisRepository.deleteByUserId(followerId);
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
