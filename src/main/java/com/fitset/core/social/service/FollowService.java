package com.fitset.core.social.service;

import com.fitset.core.social.domain.Follow;
import com.fitset.core.social.dto.FollowUserListResponse;
import com.fitset.core.social.event.FollowedEvent;
import com.fitset.core.social.event.UnfollowedEvent;
import com.fitset.core.social.repository.BlockRepository;
import com.fitset.core.social.repository.FollowRepository;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.global.common.PageQuery;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class FollowService {

    private final FollowRepository followRepository;
    private final BlockRepository blockRepository;
    private final UserProfileRepository userProfileRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public void createFollow(UUID loginUserId, UUID userId) {
        verifyMyProfileExists(loginUserId);
        verifyUserExists(userId);
        verifyNotBlockedBetween(loginUserId, userId);
        if (followRepository.existsByFollowerIdAndFolloweeId(loginUserId, userId)) {
            return;
        }

        Follow follow = followRepository.save(new Follow(loginUserId, userId));
        eventPublisher.publishEvent(new FollowedEvent(follow));
        userProfileRepository.addFollowerCount(userId, 1);
    }

    @Transactional
    public void deleteFollow(UUID loginUserId, UUID userId) {
        verifyUserExists(userId);
        if (followRepository.deleteByFollowerIdAndFolloweeId(loginUserId, userId) > 0) {
            eventPublisher.publishEvent(new UnfollowedEvent(loginUserId, userId));
            userProfileRepository.addFollowerCount(userId, -1);
        }
    }

    @Transactional(readOnly = true)
    public FollowUserListResponse getFollowers(UUID loginUserId, UUID userId, PageQuery pageQuery) {
        verifyUserExists(userId);
        verifyNotBlockedBetween(loginUserId, userId);

        List<UUID> unreachableUserIds = blockRepository.findUnreachableUserIds(loginUserId);
        Slice<Follow> follows =
                followRepository.findFollowerPage(userId, unreachableUserIds, pageQuery.toPageRequest());
        List<UUID> followerIds = followerIdsOf(follows);
        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(followerIds);
        List<UUID> followedUserIds = followRepository.findFolloweeIdsFollowedBy(loginUserId, followerIds);

        return FollowUserListResponse.of(followerIds, profiles, followedUserIds, follows.hasNext());
    }

    @Transactional(readOnly = true)
    public FollowUserListResponse getFollowings(UUID loginUserId, UUID userId, PageQuery pageQuery) {
        verifyUserExists(userId);
        verifyNotBlockedBetween(loginUserId, userId);

        List<UUID> unreachableUserIds = blockRepository.findUnreachableUserIds(loginUserId);
        Slice<Follow> follows =
                followRepository.findFollowingPage(userId, unreachableUserIds, pageQuery.toPageRequest());
        List<UUID> followeeIds = followeeIdsOf(follows);
        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(followeeIds);
        List<UUID> followedUserIds = followRepository.findFolloweeIdsFollowedBy(loginUserId, followeeIds);

        return FollowUserListResponse.of(followeeIds, profiles, followedUserIds, follows.hasNext());
    }

    @Transactional
    public void reconcileFollowerCounts() {
        int reconciledCount = userProfileRepository.reconcileFollowerCounts();
        if (reconciledCount > 0) {
            log.warn("팔로워 수가 follow 와 어긋난 프로필 {}개를 맞췄다", reconciledCount);
        }
    }

    @Transactional
    public void deleteAllOf(UUID userId) {
        userProfileRepository.subtractFollowerCountOfFolloweesOf(userId);

        followRepository.deleteAllInvolvingUser(userId);
        blockRepository.deleteAllInvolvingUser(userId);
    }

    @Transactional(readOnly = true)
    public List<UUID> findFolloweeIdsByFollowerId(UUID followerId) {
        return followRepository.findFolloweeIdsByFollowerId(followerId);
    }

    private static List<UUID> followerIdsOf(Slice<Follow> follows) {
        return follows.getContent().stream().map(Follow::getFollowerId).toList();
    }

    private static List<UUID> followeeIdsOf(Slice<Follow> follows) {
        return follows.getContent().stream().map(Follow::getFolloweeId).toList();
    }

    private void verifyUserExists(UUID userId) {
        if (!userProfileRepository.existsByUserId(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND);
        }
    }

    private void verifyMyProfileExists(UUID loginUserId) {
        if (!userProfileRepository.existsByUserId(loginUserId)) {
            throw new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND);
        }
    }

    private void verifyNotBlockedBetween(UUID userId, UUID otherUserId) {
        if (blockRepository.existsBetween(userId, otherUserId)) {
            throw new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND);
        }
    }
}
