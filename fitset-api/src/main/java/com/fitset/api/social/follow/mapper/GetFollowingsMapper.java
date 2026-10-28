package com.fitset.api.social.follow.mapper;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.api.social.follow.GetFollowingsUseCase.Output;
import com.fitset.core.domain.social.follow.FollowerCount;
import com.fitset.core.domain.user.profile.UserProfile;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class GetFollowingsMapper {

    private GetFollowingsMapper() {
    }

    public static Output toOutput(
            List<UUID> userIds,
            List<UserProfile> profiles,
            List<FollowerCount> followerCounts,
            List<UUID> followedUserIds,
            boolean hasNext
    ) {
        Map<UUID, UserProfile> profileByUserId = profiles.stream().collect(toMap(UserProfile::getUserId, identity()));
        Map<UUID, Long> followerCountByUserId = followerCounts.stream()
                .collect(toMap(FollowerCount::userId, FollowerCount::count));
        Set<UUID> followedUserIdSet = Set.copyOf(followedUserIds);

        return new Output(
                userIds.stream()
                        .map(userId -> new Output.User(
                                userId,
                                requireNonNull(profileByUserId.get(userId)).getNickname(),
                                requireNonNull(profileByUserId.get(userId)).getProfileImageUrl(),
                                followerCountByUserId.getOrDefault(userId, 0L),
                                followedUserIdSet.contains(userId)))
                        .toList(),
                hasNext);
    }
}
