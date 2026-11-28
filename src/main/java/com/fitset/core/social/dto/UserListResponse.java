package com.fitset.core.social.dto;

import com.fitset.core.user.domain.UserProfile;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record UserListResponse(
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

    public static UserListResponse of(
            List<UserProfile> profiles,
            List<UUID> followedUserIds,
            boolean hasNext
    ) {
        Set<UUID> followedUserIdSet = Set.copyOf(followedUserIds);

        return new UserListResponse(
                profiles.stream()
                        .map(profile -> toUser(profile, followedUserIdSet.contains(profile.getUserId())))
                        .toList(),
                hasNext);
    }

    private static UserResponse toUser(UserProfile profile, boolean followedByMe) {
        return new UserResponse(
                profile.getUserId(),
                profile.getNickname().getValue(),
                profile.getProfileImageUrl().getValue(),
                profile.getFollowerCount(),
                followedByMe);
    }
}
