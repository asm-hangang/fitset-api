package com.fitset.core.social.service;

import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedFanOutOutbox;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.domain.HomeTimelineSlice;
import com.fitset.core.social.domain.TimelineEntry;
import com.fitset.core.social.infra.FeedFanOutQueue;
import com.fitset.core.social.repository.FeedFanOutOutboxRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.social.repository.FeedTimelineRedisRepository;
import com.fitset.core.social.repository.FollowRepository;
import com.fitset.global.common.PageQuery;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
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

    public HomeTimelineSlice readHomeTimeline(UUID loginUserId, PageQuery pageQuery) {
        TimelineSource source = prepareTimeline(loginUserId, pageQuery);

        List<UUID> followeeIds = followRepository.findFolloweeIdsByFollowerId(loginUserId);
        List<UUID> authorIds =
                Stream.concat(Stream.of(loginUserId), followeeIds.stream()).toList();
        Slice<UUID> feedIds = feedIdPageOf(loginUserId, authorIds, pageQuery, source);

        Set<UUID> existingIds = Set.copyOf(feedRepository.findIdsByIdIn(feedIds.getContent()));
        List<UUID> existingFeedIds =
                feedIds.getContent().stream().filter(existingIds::contains).toList();

        return new HomeTimelineSlice(existingFeedIds, Set.copyOf(authorIds), feedIds.hasNext());
    }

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

    private TimelineSource prepareTimeline(UUID loginUserId, PageQuery pageQuery) {
        if (pageQuery.offset() + pageQuery.limit() >= FeedTimelineRedisRepository.CAPACITY) {
            return TimelineSource.DATABASE;
        }
        try {
            if (feedTimelineRedisRepository.isReady(loginUserId)) {
                return TimelineSource.REDIS;
            }
            return TimelineSource.REDIS_AFTER_REBUILD;
        } catch (DataAccessException e) {
            log.warn("홈 타임라인 Redis 를 쓸 수 없어 DB 로 조회한다: {}", e.getMessage());
            return TimelineSource.DATABASE;
        }
    }

    private Slice<UUID> feedIdPageOf(
            UUID loginUserId, List<UUID> authorIds, PageQuery pageQuery, TimelineSource source) {
        if (source == TimelineSource.DATABASE) {
            return feedRepository.findTimelineIdPage(
                    loginUserId, authorIds, FeedVisibility.visibleTo(false), pageQuery.toPageRequest());
        }
        if (source == TimelineSource.REDIS_AFTER_REBUILD) {
            List<TimelineEntry> entries = feedRepository.findTimelineEntries(
                    loginUserId,
                    authorIds,
                    FeedVisibility.visibleTo(false),
                    PageRequest.of(0, FeedTimelineRedisRepository.CAPACITY));
            feedTimelineRedisRepository.rebuild(loginUserId, entries);
        }
        List<UUID> feedIds =
                feedTimelineRedisRepository.findFeedIds(loginUserId, pageQuery.offset(), pageQuery.limit() + 1);

        return new SliceImpl<>(
                feedIds.stream().limit(pageQuery.limit()).toList(),
                pageQuery.toPageRequest(),
                feedIds.size() > pageQuery.limit());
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

    private enum TimelineSource {
        REDIS,
        REDIS_AFTER_REBUILD,
        DATABASE
    }
}
