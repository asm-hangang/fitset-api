package com.fitset.api.social.follow;

import com.fitset.api.social.follow.dto.FollowUserListResponse;
import com.fitset.api.social.member.service.UserReachabilityService;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.social.follow.Follow;
import com.fitset.core.domain.social.follow.FollowRepository;
import com.fitset.core.domain.social.follow.FollowedEvent;
import com.fitset.core.domain.social.follow.FollowerCounts;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        eventPublisher.publishEvent(new FollowedEvent(follow));
    }

    @Transactional
    public void deleteFollow(UUID loginUserId, UUID userId) {
        userProfileRepository.verifyExistsByUserId(userId);

        followRepository.deleteByFollowerIdAndFolloweeId(loginUserId, userId);
    }

    @Transactional(readOnly = true)
    public FollowUserListResponse getFollowers(UUID loginUserId, UUID userId, int page, int limit) {
        userReachabilityService.getReachableProfile(loginUserId, userId);

        List<UUID> unreachableUserIds = userReachabilityService.findUnreachableUserIds(loginUserId);
        Slice<Follow> follows = followRepository.findFollowerPage(
                userId, unreachableUserIds, getPageRequest(page, limit));

        List<UUID> followerIds = followerIdsOf(follows);
        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(followerIds);
        FollowerCounts followerCounts = followRepository.countFollowersByUserIdIn(followerIds);
        List<UUID> followedUserIds = followRepository.findFolloweeIdsFollowedBy(loginUserId, followerIds);

        return FollowUserListResponse.of(followerIds, profiles, followerCounts, followedUserIds, follows.hasNext());
    }

    @Transactional(readOnly = true)
    public FollowUserListResponse getFollowings(UUID loginUserId, UUID userId, int page, int limit) {
        userReachabilityService.getReachableProfile(loginUserId, userId);

        List<UUID> unreachableUserIds = userReachabilityService.findUnreachableUserIds(loginUserId);
        Slice<Follow> follows = followRepository.findFollowingPage(
                userId, unreachableUserIds, getPageRequest(page, limit));

        List<UUID> followeeIds = followeeIdsOf(follows);
        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(followeeIds);
        FollowerCounts followerCounts = followRepository.countFollowersByUserIdIn(followeeIds);
        List<UUID> followedUserIds = followRepository.findFolloweeIdsFollowedBy(loginUserId, followeeIds);

        return FollowUserListResponse.of(followeeIds, profiles, followerCounts, followedUserIds, follows.hasNext());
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
