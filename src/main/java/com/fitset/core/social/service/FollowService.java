package com.fitset.core.social.service;

import com.fitset.core.social.domain.Follow;
import com.fitset.core.social.dto.FollowUserListResponse;
import com.fitset.core.social.repository.BlockRepository;
import com.fitset.core.social.repository.FollowRepository;
import com.fitset.core.social.repository.FollowerCountRepository;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.global.common.PageQuery;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class FollowService {

    private final FollowRepository followRepository;
    private final BlockRepository blockRepository;
    private final BlockService blockService;
    private final UserProfileRepository userProfileRepository;
    private final FollowerCountRepository followerCountRepository;
    private final FollowRelationService followRelationService;

    @Transactional
    public void createFollow(UUID loginUserId, UUID userId) {
        verifyMyProfileExists(loginUserId);
        verifyUserExists(userId);
        blockService.verifyNotBlockedBetween(loginUserId, userId);
        followRelationService.follow(loginUserId, userId);
    }

    @Transactional
    public void deleteFollow(UUID loginUserId, UUID userId) {
        verifyUserExists(userId);
        followRelationService.unfollow(loginUserId, userId);
    }

    @Transactional(readOnly = true)
    public FollowUserListResponse getFollowers(UUID loginUserId, UUID userId, PageQuery pageQuery) {
        verifyUserExists(userId);
        blockService.verifyNotBlockedBetween(loginUserId, userId);

        List<UUID> unreachableUserIds = blockRepository.findUnreachableUserIds(loginUserId);
        Slice<Follow> follows =
                followRepository.findFollowerPage(userId, unreachableUserIds, pageQuery.toPageRequest());
        List<UUID> followerIds =
                follows.getContent().stream().map(Follow::getFollowerId).toList();
        return toFollowUserPage(loginUserId, followerIds, follows.hasNext());
    }

    @Transactional(readOnly = true)
    public FollowUserListResponse getFollowings(UUID loginUserId, UUID userId, PageQuery pageQuery) {
        verifyUserExists(userId);
        blockService.verifyNotBlockedBetween(loginUserId, userId);

        List<UUID> unreachableUserIds = blockRepository.findUnreachableUserIds(loginUserId);
        Slice<Follow> follows =
                followRepository.findFollowingPage(userId, unreachableUserIds, pageQuery.toPageRequest());
        List<UUID> followeeIds =
                follows.getContent().stream().map(Follow::getFolloweeId).toList();
        return toFollowUserPage(loginUserId, followeeIds, follows.hasNext());
    }

    @Transactional
    public void reconcileFollowerCounts() {
        int reconciledCount = followerCountRepository.reconcileFollowerCounts();
        if (reconciledCount > 0) {
            log.warn("팔로워 수가 follow 와 어긋난 프로필 {}개를 맞췄다", reconciledCount);
        }
    }

    @Transactional
    public void deleteAllOf(UUID userId) {
        followerCountRepository.decrementForFolloweesOf(userId);

        followRepository.deleteAllInvolvingUser(userId);
        blockRepository.deleteAllInvolvingUser(userId);
    }

    @Transactional(readOnly = true)
    public List<UUID> findFolloweeIdsByFollowerId(UUID followerId) {
        return followRepository.findFolloweeIdsByFollowerId(followerId);
    }

    private void verifyUserExists(UUID userId) {
        if (!userProfileRepository.existsByUserId(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND);
        }
    }

    private FollowUserListResponse toFollowUserPage(UUID loginUserId, List<UUID> userIds, boolean hasNext) {
        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(userIds);
        List<UUID> followedUserIds = followRepository.findFolloweeIdsFollowedBy(loginUserId, userIds);

        return FollowUserListResponse.of(userIds, profiles, followedUserIds, hasNext);
    }

    private void verifyMyProfileExists(UUID loginUserId) {
        if (!userProfileRepository.existsByUserId(loginUserId)) {
            throw new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND);
        }
    }
}
