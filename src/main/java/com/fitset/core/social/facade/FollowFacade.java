package com.fitset.core.social.facade;

import com.fitset.core.social.domain.Follow;
import com.fitset.core.social.dto.FollowUserListResponse;
import com.fitset.core.social.service.FollowService;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.service.ProfileService;
import com.fitset.global.common.PageQuery;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class FollowFacade {

    private final FollowService followService;
    private final ProfileService profileService;

    @Transactional
    public void createFollow(UUID loginUserId, UUID userId) {
        profileService.verifyMyProfileExists(loginUserId);
        profileService.verifyExistsByUserId(userId);

        if (followService.createFollow(loginUserId, userId)) {
            profileService.addFollowerCount(userId, 1);
        }
    }

    @Transactional
    public void deleteFollow(UUID loginUserId, UUID userId) {
        profileService.verifyExistsByUserId(userId);

        if (followService.deleteFollow(loginUserId, userId)) {
            profileService.addFollowerCount(userId, -1);
        }
    }

    @Transactional(readOnly = true)
    public FollowUserListResponse getFollowers(UUID loginUserId, UUID userId, PageQuery pageQuery) {
        profileService.verifyExistsByUserId(userId);
        Slice<Follow> follows = followService.getFollowerPage(loginUserId, userId, pageQuery);

        List<UUID> followerIds = followerIdsOf(follows);
        List<UserProfile> profiles = profileService.getProfilesByUserIds(followerIds);
        List<UUID> followedUserIds = followService.findFolloweeIdsFollowedBy(loginUserId, followerIds);

        return FollowUserListResponse.of(followerIds, profiles, followedUserIds, follows.hasNext());
    }

    @Transactional(readOnly = true)
    public FollowUserListResponse getFollowings(UUID loginUserId, UUID userId, PageQuery pageQuery) {
        profileService.verifyExistsByUserId(userId);
        Slice<Follow> follows = followService.getFollowingPage(loginUserId, userId, pageQuery);

        List<UUID> followeeIds = followeeIdsOf(follows);
        List<UserProfile> profiles = profileService.getProfilesByUserIds(followeeIds);
        List<UUID> followedUserIds = followService.findFolloweeIdsFollowedBy(loginUserId, followeeIds);

        return FollowUserListResponse.of(followeeIds, profiles, followedUserIds, follows.hasNext());
    }

    public void reconcileFollowerCounts() {
        profileService.reconcileFollowerCounts();
    }

    private static List<UUID> followerIdsOf(Slice<Follow> follows) {
        return follows.getContent().stream().map(Follow::getFollowerId).toList();
    }

    private static List<UUID> followeeIdsOf(Slice<Follow> follows) {
        return follows.getContent().stream().map(Follow::getFolloweeId).toList();
    }
}
