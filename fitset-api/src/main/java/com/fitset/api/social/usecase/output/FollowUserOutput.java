package com.fitset.api.social.usecase.output;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.domain.social.FollowerCount;
import com.fitset.core.domain.user.UserProfile;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public record FollowUserOutput(
        UUID userId,
        String nickname,
        String profileImageUrl,
        long followerCount,
        boolean followedByMe
) {

    public static List<FollowUserOutput> ofAll(
            List<UUID> userIds,
            List<UserProfile> profiles,
            List<FollowerCount> followerCounts,
            List<UUID> followedUserIds
    ) {
        Map<UUID, UserProfile> profileByUserId = profiles.stream().collect(toMap(UserProfile::getUserId, identity()));
        Map<UUID, Long> followerCountByUserId =
                followerCounts.stream().collect(toMap(FollowerCount::userId, FollowerCount::count));
        Set<UUID> followedUserIdSet = Set.copyOf(followedUserIds);

        return userIds.stream()
                .map(userId -> new FollowUserOutput(
                        userId,
                        profileByUserId.get(userId).getNickname(),
                        profileByUserId.get(userId).getProfileImageUrl(),
                        followerCountByUserId.getOrDefault(userId, 0L),
                        followedUserIdSet.contains(userId)))
                .toList();
    }
}
