package com.fitset.api.social.member;

import com.fitset.api.social.member.mapper.GetRecommendedUsersMapper;
import com.fitset.api.social.member.service.UserReachabilityService;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.social.follow.FollowRepository;
import com.fitset.core.domain.social.follow.FollowerCount;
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
public class GetRecommendedUsersUseCase {

    private final FollowRepository followRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserReachabilityService userReachabilityService;

    public record Input(
            UUID loginUserId,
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
        PageRequest pageRequest = PageQuery.of(input.page(), input.limit()).toPageRequest();
        List<UUID> unreachableUserIds = userReachabilityService.findUnreachableUserIds(input.loginUserId());
        Slice<UUID> userIds = followRepository.findRecommendedUserIds(
                input.loginUserId(), unreachableUserIds, pageRequest);

        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(userIds.getContent());
        List<FollowerCount> followerCounts = followRepository.countFollowersByUserIdIn(userIds.getContent());

        return GetRecommendedUsersMapper.toOutput(userIds.getContent(), profiles, followerCounts, userIds.hasNext());
    }
}
