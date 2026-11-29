package com.fitset.core.social.service;

import com.fitset.core.social.domain.FeedCard;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.domain.HomeTimelinePage;
import com.fitset.core.social.domain.TimelineEntry;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.social.repository.FeedTimelineRedisRepository;
import com.fitset.core.social.repository.FollowRepository;
import com.fitset.global.common.PageQuery;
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
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class HomeTimelineReader {

    private final FeedTimelineRedisRepository feedTimelineRedisRepository;
    private final FeedRepository feedRepository;
    private final FollowRepository followRepository;
    private final FeedCardReader feedCardReader;

    public HomeTimelinePage read(UUID loginUserId, PageQuery pageQuery) {
        TimelineSource source = prepareTimeline(loginUserId, pageQuery);

        List<UUID> followeeIds = followRepository.findFolloweeIdsByFollowerId(loginUserId);
        List<UUID> authorIds =
                Stream.concat(Stream.of(loginUserId), followeeIds.stream()).toList();
        Slice<UUID> feedIds = feedIdPageOf(loginUserId, authorIds, pageQuery, source);

        Set<UUID> existingIds = Set.copyOf(feedRepository.findIdsByIdIn(feedIds.getContent()));
        List<UUID> existingFeedIds =
                feedIds.getContent().stream().filter(existingIds::contains).toList();

        Set<UUID> authorIdSet = Set.copyOf(authorIds);
        List<FeedCard> timelineCards = feedCardReader.readAll(existingFeedIds);
        if (timelineCards.stream().anyMatch(card -> !authorIdSet.contains(card.userId()))) {
            feedTimelineRedisRepository.deleteByUserId(loginUserId);
        }
        List<FeedCard> cards = timelineCards.stream()
                .filter(card -> card.isOnTimelineOf(loginUserId, authorIdSet))
                .toList();

        return new HomeTimelinePage(cards, feedIds.hasNext());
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

    private enum TimelineSource {
        REDIS,
        REDIS_AFTER_REBUILD,
        DATABASE
    }
}
