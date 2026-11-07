package com.fitset.api.dto;

import com.fitset.domain.training.workout.domain.WeeklyStreak;
import com.fitset.domain.user.profile.UserProfile;
import java.util.UUID;

public record SocialProfileResponse(
        UUID userId,
        String nickname,
        String profileImageUrl,
        long workoutCount,
        int weeklyStreak,
        long followerCount,
        long followingCount,
        boolean followedByMe
) {

    public static SocialProfileResponse of(
            UserProfile profile,
            long workoutCount,
            WeeklyStreak weeklyStreak,
            long followingCount,
            boolean followedByMe
    ) {
        return new SocialProfileResponse(
                profile.getUserId(),
                profile.getNickname().getValue(),
                profile.getProfileImageUrl().getValue(),
                workoutCount,
                weeklyStreak.weeks(),
                profile.getFollowerCount(),
                followingCount,
                followedByMe);
    }
}
