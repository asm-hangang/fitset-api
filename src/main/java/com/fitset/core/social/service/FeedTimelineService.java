package com.fitset.core.social.service;

import com.fitset.core.social.cache.RedisFeedTimelineCache;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.domain.HomeTimelineSlice;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.social.repository.FollowRepository;
import com.fitset.global.common.PageQuery;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FeedTimelineService {

    private final MeterRegistry meterRegistry;
    private final RedisFeedTimelineCache redisFeedTimelineCache;
    private final FeedRepository feedRepository;
    private final FollowRepository followRepository;

    public HomeTimelineSlice readHomeTimeline(UUID loginUserId, PageQuery pageQuery) {

        List<UUID> followeeIds = followRepository.findFolloweeIdsByFollowerId(loginUserId);
        List<UUID> authorIds = HomeTimelineSlice.authorIdsOf(loginUserId, followeeIds);
        Slice<UUID> feedIds = redisFeedTimelineCache
                .findPage(loginUserId, pageQuery, capacity -> {
                    meterRegistry.counter("fitset.feed.timeline.rebuild").increment();
                    return feedRepository.findTimelineEntries(
                            loginUserId, authorIds, FeedVisibility.visibleToFollowers(), PageRequest.of(0, capacity));
                })
                .orElseGet(() -> {
                    meterRegistry.counter("fitset.feed.timeline.fallback").increment();
                    return feedRepository.findTimelineIdPage(
                            loginUserId, authorIds, FeedVisibility.visibleToFollowers(), pageQuery.toPageRequest());
                });
        meterRegistry.counter("fitset.feed.timeline.read").increment();

        List<UUID> existingFeedIds = feedRepository.findIdsByIdIn(feedIds.getContent());

        return HomeTimelineSlice.ofExisting(feedIds.getContent(), existingFeedIds, authorIds, feedIds.hasNext());
    }

    public void resetFollowerTimeline(UUID followerId) {
        redisFeedTimelineCache.deleteByUserId(followerId);
    }
}
