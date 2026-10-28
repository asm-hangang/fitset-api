package com.fitset.api.social.follow;

import com.fitset.api.social.follow.mapper.GetFollowingsMapper;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.social.follow.Follow;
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
public class GetFollowingsUseCase {

    private final FollowRepository followRepository;
    private final UserProfileRepository userProfileRepository;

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
        userProfileRepository.verifyExistsByUserId(input.userId());

        PageRequest pageRequest = PageQuery.of(input.page(), input.limit()).toPageRequest();
        Slice<Follow> follows = followRepository.findFollowingPage(input.userId(), pageRequest);

        List<UUID> followeeIds = followeeIdsOf(follows);
        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(followeeIds);
        List<FollowerCount> followerCounts = followRepository.countFollowersByUserIdIn(followeeIds);
        List<UUID> followedUserIds = followRepository.findFolloweeIdsFollowedBy(input.loginUserId(), followeeIds);

        return GetFollowingsMapper.toOutput(followeeIds, profiles, followerCounts, followedUserIds, follows.hasNext());
    }

    private List<UUID> followeeIdsOf(Slice<Follow> follows) {
        return follows.getContent().stream().map(Follow::getFolloweeId).toList();
    }
}
