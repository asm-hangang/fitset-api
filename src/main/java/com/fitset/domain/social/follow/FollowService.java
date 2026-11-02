package com.fitset.domain.social.follow;

import com.fitset.api.dto.FollowUserListResponse;
import com.fitset.domain.social.member.UserReachabilityService;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.global.common.PageQuery;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class FollowService {

    private final FollowRepository followRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserReachabilityService userReachabilityService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public void createFollow(UUID loginUserId, UUID userId) {
        userProfileRepository.verifyMyProfileExists(loginUserId);
        userReachabilityService.getReachableProfile(loginUserId, userId);

        if (followRepository.existsByFollowerIdAndFolloweeId(loginUserId, userId)) {
            return;
        }

        Follow follow = followRepository.save(new Follow(loginUserId, userId));
        userProfileRepository.addFollowerCount(userId, 1);
        eventPublisher.publishEvent(new FollowedEvent(follow));
    }

    @Transactional
    public void deleteFollow(UUID loginUserId, UUID userId) {
        userProfileRepository.verifyExistsByUserId(userId);

        int unfollowed = followRepository.deleteByFollowerIdAndFolloweeId(loginUserId, userId);
        userProfileRepository.addFollowerCount(userId, -unfollowed);
        eventPublisher.publishEvent(new UnfollowedEvent(loginUserId, userId));
    }

    @Transactional(readOnly = true)
    public FollowUserListResponse getFollowers(UUID loginUserId, UUID userId, int page, int limit) {
        userReachabilityService.getReachableProfile(loginUserId, userId);

        List<UUID> unreachableUserIds = userReachabilityService.findUnreachableUserIds(loginUserId);
        Slice<Follow> follows = followRepository.findFollowerPage(
                userId, unreachableUserIds, getPageRequest(page, limit));

        List<UUID> followerIds = followerIdsOf(follows);
        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(followerIds);
        List<UUID> followedUserIds = followRepository.findFolloweeIdsFollowedBy(loginUserId, followerIds);

        return FollowUserListResponse.of(followerIds, profiles, followedUserIds, follows.hasNext());
    }

    @Transactional(readOnly = true)
    public FollowUserListResponse getFollowings(UUID loginUserId, UUID userId, int page, int limit) {
        userReachabilityService.getReachableProfile(loginUserId, userId);

        List<UUID> unreachableUserIds = userReachabilityService.findUnreachableUserIds(loginUserId);
        Slice<Follow> follows = followRepository.findFollowingPage(
                userId, unreachableUserIds, getPageRequest(page, limit));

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

    private static PageRequest getPageRequest(int page, int limit) {
        return PageQuery.of(page, limit).toPageRequest();
    }

    private List<UUID> followerIdsOf(Slice<Follow> follows) {
        return follows.getContent().stream().map(Follow::getFollowerId).toList();
    }

    private List<UUID> followeeIdsOf(Slice<Follow> follows) {
        return follows.getContent().stream().map(Follow::getFolloweeId).toList();
    }
}
