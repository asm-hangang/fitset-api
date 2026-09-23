package com.fitset.social.dto;

import com.fitset.user.domain.UserProfile;
import java.util.UUID;

public record SocialProfileResponse(
        UUID userId,
        String nickname,
        String profileImageUrl,
        long workoutCount,
        long followerCount,
        long followingCount,
        boolean followedByMe
) {

    public static SocialProfileResponse of(
            UserProfile profile,
            long workoutCount,
            long followerCount,
            long followingCount,
            boolean followedByMe
    ) {
        return new SocialProfileResponse(
                profile.getUserId(),
                profile.getNickname(),
                profile.getProfileImageUrl(),
                workoutCount,
                followerCount,
                followingCount,
                followedByMe);
    }
}
