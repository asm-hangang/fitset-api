package com.fitset.api.dto;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.domain.social.follow.FollowerCounts;
import com.fitset.domain.user.profile.UserProfile;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public record FollowUserListResponse(
        List<UserResponse> items,
        boolean hasNext
) {

    public record UserResponse(
            UUID userId,
            String nickname,
            String profileImageUrl,
            long followerCount,
            boolean followedByMe
    ) {
    }

    public static FollowUserListResponse of(
            List<UUID> userIds,
            List<UserProfile> profiles,
            FollowerCounts followerCounts,
            List<UUID> followedUserIds,
            boolean hasNext
    ) {
        Map<UUID, UserProfile> profileByUserId = profiles.stream().collect(toMap(UserProfile::getUserId, identity()));
        Set<UUID> followedUserIdSet = Set.copyOf(followedUserIds);

        return new FollowUserListResponse(
                userIds.stream()
                        .map(userId -> toUser(
                                requireNonNull(profileByUserId.get(userId)),
                                followerCounts.countOf(userId),
                                followedUserIdSet.contains(userId)))
                        .toList(),
                hasNext);
    }

    private static UserResponse toUser(UserProfile profile, long followerCount, boolean followedByMe) {
        return new UserResponse(
                profile.getUserId(),
                profile.getNickname().getValue(),
                profile.getProfileImageUrl().getValue(),
                followerCount,
                followedByMe);
    }
}
