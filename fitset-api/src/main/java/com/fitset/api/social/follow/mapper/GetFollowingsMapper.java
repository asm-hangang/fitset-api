package com.fitset.api.social.follow.mapper;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.api.social.follow.GetFollowingsUseCase.Output;
import com.fitset.core.domain.social.follow.FollowerCounts;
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
            FollowerCounts followerCounts,
            List<UUID> followedUserIds,
            boolean hasNext
    ) {
        Map<UUID, UserProfile> profileByUserId = profiles.stream().collect(toMap(UserProfile::getUserId, identity()));
        Set<UUID> followedUserIdSet = Set.copyOf(followedUserIds);

        return new Output(
                userIds.stream()
                        .map(userId -> new Output.User(
                                userId,
                                requireNonNull(profileByUserId.get(userId)).getNickname(),
                                requireNonNull(profileByUserId.get(userId)).getProfileImageUrl(),
                                followerCounts.countOf(userId),
                                followedUserIdSet.contains(userId)))
                        .toList(),
                hasNext);
    }
}
