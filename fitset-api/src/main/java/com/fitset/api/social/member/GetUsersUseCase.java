package com.fitset.api.social.member;

import com.fitset.api.social.member.mapper.GetUsersMapper;
import com.fitset.api.social.member.service.UserReachabilityService;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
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
public class GetUsersUseCase {

    private final UserProfileRepository userProfileRepository;
    private final FollowRepository followRepository;
    private final UserReachabilityService userReachabilityService;

    public record Input(
            UUID loginUserId,
            String nickname,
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
        if (input.nickname().isBlank()) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }

        PageRequest pageRequest = PageQuery.of(input.page(), input.limit()).toPageRequest();
        List<UUID> unreachableUserIds = userReachabilityService.findUnreachableUserIds(input.loginUserId());
        Slice<UserProfile> profiles = userProfileRepository.findPageByNicknameContaining(
                input.nickname().strip(), input.loginUserId(), unreachableUserIds, pageRequest);

        List<UUID> userIds = userIdsOf(profiles);
        List<FollowerCount> followerCounts = followRepository.countFollowersByUserIdIn(userIds);
        List<UUID> followedUserIds = followRepository.findFolloweeIdsFollowedBy(input.loginUserId(), userIds);

        return GetUsersMapper.toOutput(userIds, profiles.getContent(), followerCounts, followedUserIds, profiles.hasNext());
    }

    private List<UUID> userIdsOf(Slice<UserProfile> profiles) {
        return profiles.getContent().stream().map(UserProfile::getUserId).toList();
    }
}
