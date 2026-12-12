package com.fitset.core.social.service;

import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.domain.HomeTimelineSlice;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.social.repository.FeedTimelineRedisRepository;
import com.fitset.core.social.repository.FollowRepository;
import com.fitset.global.common.PageQuery;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FeedTimelineService {

    private final FeedTimelineRedisRepository feedTimelineRedisRepository;
    private final FeedRepository feedRepository;
    private final FollowRepository followRepository;

    public HomeTimelineSlice readHomeTimeline(UUID loginUserId, PageQuery pageQuery) {

        List<UUID> followeeIds = followRepository.findFolloweeIdsByFollowerId(loginUserId);
        List<UUID> authorIds = HomeTimelineSlice.authorIdsOf(loginUserId, followeeIds);
        Slice<UUID> feedIds = feedTimelineRedisRepository
                .findPage(
                        loginUserId,
                        pageQuery,
                        capacity -> feedRepository.findTimelineEntries(
                                loginUserId,
                                authorIds,
                                FeedVisibility.visibleToFollowers(),
                                PageRequest.of(0, capacity)))
                .orElseGet(() -> feedRepository.findTimelineIdPage(
                        loginUserId, authorIds, FeedVisibility.visibleToFollowers(), pageQuery.toPageRequest()));

        List<UUID> existingFeedIds = feedRepository.findIdsByIdIn(feedIds.getContent());

        return HomeTimelineSlice.ofExisting(feedIds.getContent(), existingFeedIds, authorIds, feedIds.hasNext());
    }

    public void resetFollowerTimeline(UUID followerId) {
        feedTimelineRedisRepository.deleteByUserId(followerId);
    }
}
