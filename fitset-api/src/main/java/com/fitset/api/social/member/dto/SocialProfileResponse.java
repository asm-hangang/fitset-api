package com.fitset.api.social.member.dto;

import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.workout.WeeklyStreak;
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
            long followerCount,
            long followingCount,
            boolean followedByMe
    ) {
        return new SocialProfileResponse(
                profile.getUserId(),
                profile.getNickname(),
                profile.getProfileImageUrl(),
                workoutCount,
                weeklyStreak.weeks(),
                followerCount,
                followingCount,
                followedByMe);
    }
}
