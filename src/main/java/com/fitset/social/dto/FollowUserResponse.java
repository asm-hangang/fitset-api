package com.fitset.social.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.social.domain.FollowerCount;
import com.fitset.user.domain.UserProfile;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public record FollowUserResponse(
        UUID userId,
        String nickname,
        String profileImageUrl,
        long followerCount,
        boolean followedByMe
) {

    public static List<FollowUserResponse> ofAll(
            List<UUID> userIds,
            List<UserProfile> profiles,
            List<FollowerCount> followerCounts,
            List<UUID> followedUserIds
    ) {
        Map<UUID, UserProfile> profileByUserId = profiles.stream()
                .collect(toMap(UserProfile::getUserId, identity()));
        Map<UUID, Long> followerCountByUserId = followerCounts.stream()
                .collect(toMap(FollowerCount::userId, FollowerCount::count));
        Set<UUID> followedUserIdSet = Set.copyOf(followedUserIds);

        return userIds.stream()
                .map(userId -> {
                    UserProfile profile = profileByUserId.get(userId);
                    return new FollowUserResponse(
                            userId,
                            profile.getNickname(),
                            profile.getProfileImageUrl(),
                            followerCountByUserId.getOrDefault(userId, 0L),
                            followedUserIdSet.contains(userId));
                })
                .toList();
    }
}
