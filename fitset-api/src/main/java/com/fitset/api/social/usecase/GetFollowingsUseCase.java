package com.fitset.api.social.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.social.Follow;
import com.fitset.core.domain.social.FollowerCount;
import com.fitset.core.domain.social.repository.FollowRepository;
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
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

    public Output execute(Input input) {
        userProfileRepository.verifyExistsByUserId(input.userId());
        Slice<Follow> follows = followRepository.findFollowingPage(
                input.userId(), PageQuery.of(input.page(), input.limit()).toPageRequest());
        List<UUID> followeeIds = follows.getContent().stream().map(Follow::getFolloweeId).toList();
        Map<UUID, UserProfile> profileByUserId = userProfileRepository.findAllByUserIdIn(followeeIds).stream()
                .collect(toMap(UserProfile::getUserId, identity()));
        Map<UUID, Long> followerCountByUserId = followRepository.countFollowersByUserIdIn(followeeIds).stream()
                .collect(toMap(FollowerCount::userId, FollowerCount::count));
        Set<UUID> followedUserIds = Set.copyOf(followRepository.findFolloweeIdsFollowedBy(input.loginUserId(), followeeIds));

        return new Output(
                followeeIds.stream()
                        .map(userId -> new Output.User(
                                userId,
                                profileByUserId.get(userId).getNickname(),
                                profileByUserId.get(userId).getProfileImageUrl(),
                                followerCountByUserId.getOrDefault(userId, 0L),
                                followedUserIds.contains(userId)))
                        .toList(),
                follows.hasNext());
    }
}
