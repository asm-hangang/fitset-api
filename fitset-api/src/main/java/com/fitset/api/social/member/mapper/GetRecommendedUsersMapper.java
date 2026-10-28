package com.fitset.api.social.member.mapper;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.api.social.member.GetRecommendedUsersUseCase.Output;
import com.fitset.core.domain.social.follow.FollowerCount;
import com.fitset.core.domain.user.profile.UserProfile;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class GetRecommendedUsersMapper {

    private GetRecommendedUsersMapper() {
    }

    public static Output toOutput(
            List<UUID> userIds,
            List<UserProfile> profiles,
            List<FollowerCount> followerCounts,
            boolean hasNext
    ) {
        Map<UUID, UserProfile> profileByUserId = profiles.stream().collect(toMap(UserProfile::getUserId, identity()));
        Map<UUID, Long> followerCountByUserId = followerCounts.stream()
                .collect(toMap(FollowerCount::userId, FollowerCount::count));

        return new Output(
                userIds.stream()
                        .map(userId -> new Output.User(
                                userId,
                                requireNonNull(profileByUserId.get(userId)).getNickname(),
                                requireNonNull(profileByUserId.get(userId)).getProfileImageUrl(),
                                followerCountByUserId.getOrDefault(userId, 0L),
                                false))
                        .toList(),
                hasNext);
    }
}
