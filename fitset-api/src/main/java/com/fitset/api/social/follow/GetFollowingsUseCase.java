package com.fitset.api.social.follow;

import com.fitset.api.social.follow.mapper.GetFollowingsMapper;
import com.fitset.api.social.member.service.UserReachabilityService;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.social.follow.Follow;
import com.fitset.core.domain.social.follow.FollowRepository;
import com.fitset.core.domain.social.follow.FollowerCounts;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class GetFollowingsUseCase {

    private final FollowRepository followRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserReachabilityService userReachabilityService;

    public record Input(
            UUID loginUserId,
            UUID userId,
            int page,
            int limit
    ) {
    }

    public record Output(
            List<User> items,
            boolean hasNext
    ) {

        public record User(
                UUID userId,
                String nickname,
                String profileImageUrl,
                long followerCount,
                boolean followedByMe
        ) {
        }
    }

    @Transactional(readOnly = true)
    public Output execute(Input input) {
        userReachabilityService.getReachableProfile(input.loginUserId(), input.userId());

        List<UUID> unreachableUserIds = userReachabilityService.findUnreachableUserIds(input.loginUserId());
        Slice<Follow> follows = followRepository.findFollowingPage(
                input.userId(), unreachableUserIds, getPageRequest(input));

        List<UUID> followeeIds = followeeIdsOf(follows);
        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(followeeIds);
        FollowerCounts followerCounts = followRepository.countFollowersByUserIdIn(followeeIds);
        List<UUID> followedUserIds = followRepository.findFolloweeIdsFollowedBy(input.loginUserId(), followeeIds);

        return GetFollowingsMapper.toOutput(followeeIds, profiles, followerCounts, followedUserIds, follows.hasNext());
    }

    private static PageRequest getPageRequest(Input input) {
        return PageQuery.of(input.page(), input.limit()).toPageRequest();
    }

    private List<UUID> followeeIdsOf(Slice<Follow> follows) {
        return follows.getContent().stream().map(Follow::getFolloweeId).toList();
    }
}
