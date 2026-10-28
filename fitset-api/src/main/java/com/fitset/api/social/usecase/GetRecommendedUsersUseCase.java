package com.fitset.api.social.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.social.FollowerCount;
import com.fitset.core.domain.social.repository.FollowRepository;
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetRecommendedUsersUseCase {

    private final FollowRepository followRepository;
    private final UserProfileRepository userProfileRepository;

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

    public Output execute(Input input) {
        Slice<UUID> userIds = followRepository.findRecommendedUserIds(
                input.loginUserId(), PageQuery.of(input.page(), input.limit()).toPageRequest());
        Map<UUID, UserProfile> profileByUserId = userProfileRepository.findAllByUserIdIn(userIds.getContent()).stream()
                .collect(toMap(UserProfile::getUserId, identity()));
        Map<UUID, Long> followerCountByUserId = followRepository.countFollowersByUserIdIn(userIds.getContent()).stream()
                .collect(toMap(FollowerCount::userId, FollowerCount::count));

        return new Output(
                userIds.getContent().stream()
                        .map(userId -> new Output.User(
                                userId,
                                profileByUserId.get(userId).getNickname(),
                                profileByUserId.get(userId).getProfileImageUrl(),
                                followerCountByUserId.getOrDefault(userId, 0L),
                                false))
                        .toList(),
                userIds.hasNext());
    }
}
