package com.fitset.core.social.service;

import com.fitset.core.social.domain.Follow;
import com.fitset.core.social.event.FollowedEvent;
import com.fitset.core.social.event.UnfollowedEvent;
import com.fitset.core.social.repository.BlockRepository;
import com.fitset.core.social.repository.FollowRepository;
import com.fitset.global.common.PageQuery;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FollowService {

    private final FollowRepository followRepository;
    private final BlockRepository blockRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public boolean createFollow(UUID loginUserId, UUID userId) {
        blockRepository.verifyNotBlockedBetween(loginUserId, userId);

        if (followRepository.existsByFollowerIdAndFolloweeId(loginUserId, userId)) {
            return false;
        }

        Follow follow = followRepository.save(new Follow(loginUserId, userId));
        eventPublisher.publishEvent(new FollowedEvent(follow));

        return true;
    }

    @Transactional
    public boolean deleteFollow(UUID loginUserId, UUID userId) {
        if (followRepository.deleteByFollowerIdAndFolloweeId(loginUserId, userId) > 0) {
            eventPublisher.publishEvent(new UnfollowedEvent(loginUserId, userId));
            return true;
        }

        return false;
    }

    @Transactional(readOnly = true)
    public Slice<Follow> getFollowerPage(UUID loginUserId, UUID userId, PageQuery pageQuery) {
        blockRepository.verifyNotBlockedBetween(loginUserId, userId);

        List<UUID> unreachableUserIds = blockRepository.findUnreachableUserIds(loginUserId);

        return followRepository.findFollowerPage(userId, unreachableUserIds, pageQuery.toPageRequest());
    }

    @Transactional(readOnly = true)
    public Slice<Follow> getFollowingPage(UUID loginUserId, UUID userId, PageQuery pageQuery) {
        blockRepository.verifyNotBlockedBetween(loginUserId, userId);

        List<UUID> unreachableUserIds = blockRepository.findUnreachableUserIds(loginUserId);

        return followRepository.findFollowingPage(userId, unreachableUserIds, pageQuery.toPageRequest());
    }

    @Transactional(readOnly = true)
    public List<UUID> findFolloweeIdsFollowedBy(UUID followerId, Collection<UUID> userIds) {
        return followRepository.findFolloweeIdsFollowedBy(followerId, userIds);
    }

    @Transactional(readOnly = true)
    public List<UUID> findFolloweeIdsByFollowerId(UUID followerId) {
        return followRepository.findFolloweeIdsByFollowerId(followerId);
    }

    @Transactional(readOnly = true)
    public long countFollowers(UUID userId) {
        return followRepository.countByFolloweeId(userId);
    }

    @Transactional(readOnly = true)
    public long countFollowing(UUID userId) {
        return followRepository.countByFollowerId(userId);
    }
}
