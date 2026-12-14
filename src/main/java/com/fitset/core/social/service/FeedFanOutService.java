package com.fitset.core.social.service;

import com.fitset.core.social.cache.RedisFeedTimelineCache;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedFanOutOutbox;
import com.fitset.core.social.domain.TimelineEntry;
import com.fitset.core.social.infra.FeedFanOutQueue;
import com.fitset.core.social.repository.FeedFanOutOutboxRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.social.repository.FollowRepository;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.ConcurrentLruCache;

@Slf4j
@Service
@RequiredArgsConstructor
public class FeedFanOutService {

    private final MeterRegistry meterRegistry;
    private final Clock clock;

    private static final Duration RELAY_DELAY = Duration.ofSeconds(10);
    private static final int MAX_CONSECUTIVE_FAILURES = 3;
    private static final int RELAY_BATCH_SIZE = 1000;

    private final ConcurrentLruCache<UUID, Retry> retries =
            new ConcurrentLruCache<>(RELAY_BATCH_SIZE, id -> new Retry());

    private final RedisFeedTimelineCache redisFeedTimelineCache;
    private final FeedFanOutOutboxRepository feedFanOutOutboxRepository;
    private final FeedRepository feedRepository;
    private final FollowRepository followRepository;
    private final FeedFanOutQueue feedFanOutQueue;
    private final TransactionTemplate transactionTemplate;

    public void relayFanOut(UUID feedId) {
        publish(feedId);
        transactionTemplate.executeWithoutResult(status -> feedFanOutOutboxRepository.deleteByFeedId(feedId));
    }

    public void retryPendingFanOuts() {
        List<FeedFanOutOutbox> pendingOutboxes = feedFanOutOutboxRepository.findAllByCreatedAtBeforeOrderByCreatedAt(
                clock.instant().minus(RELAY_DELAY), PageRequest.of(0, RELAY_BATCH_SIZE));
        Duration oldest = pendingOutboxes.isEmpty()
                ? Duration.ZERO
                : Duration.between(pendingOutboxes.getFirst().getCreatedAt(), clock.instant());
        meterRegistry.summary("fitset.feed.outbox.oldest.seconds").record(oldest.toSeconds());

        List<UUID> relayedIds = new ArrayList<>();
        int consecutiveFailures = 0;
        RuntimeException failure = null;
        for (FeedFanOutOutbox outbox : pendingOutboxes) {
            Retry retry = retries.get(outbox.getId());
            if (retry.isWaiting(clock.instant())) {
                continue;
            }
            try {
                publish(outbox.getFeedId());
                retries.remove(outbox.getId());
                relayedIds.add(outbox.getId());
                consecutiveFailures = 0;
            } catch (RuntimeException e) {
                meterRegistry.counter("fitset.feed.outbox.retry.failure").increment();
                int attempts = retry.defer(clock.instant());
                if (attempts >= 3) {
                    meterRegistry.counter("fitset.feed.outbox.retry.repeated").increment();
                    log.warn("피드 반복 전송 실패 feedId={} attempts={}", outbox.getFeedId(), attempts);
                }
                failure = e;
                if (++consecutiveFailures >= MAX_CONSECUTIVE_FAILURES) {
                    break;
                }
            }
        }
        if (!relayedIds.isEmpty()) {
            transactionTemplate.executeWithoutResult(
                    status -> feedFanOutOutboxRepository.deleteAllByIdInBatch(relayedIds));
        }
        if (failure != null) {
            throw failure;
        }
    }

    public void fanOut(UUID feedId) {
        feedRepository.findById(feedId).ifPresent(feed -> {
            redisFeedTimelineCache.pushToAll(
                    timelineOwnerIdsOf(feed), new TimelineEntry(feed.getId(), feed.getCreatedAt()));
            meterRegistry.timer("fitset.feed.delivery").record(Duration.between(feed.getCreatedAt(), clock.instant()));
        });
    }

    private static final class Retry {
        private int failures;
        private volatile Instant nextAttempt = Instant.MIN;

        boolean isWaiting(Instant now) {
            return now.isBefore(nextAttempt);
        }

        synchronized int defer(Instant now) {
            long minutes = 1L << Math.min(failures, 4);
            nextAttempt = now.plus(Duration.ofMinutes(minutes));
            return ++failures;
        }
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
