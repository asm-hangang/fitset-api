package com.fitset.social.dto;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.user.domain.UserProfile;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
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

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    public static SocialProfileResponse of(
            UserProfile profile,
            List<Instant> workoutStartedAts,
            Instant now,
            long followerCount,
            long followingCount,
            boolean followedByMe
    ) {
        return new SocialProfileResponse(
                profile.getUserId(),
                profile.getNickname(),
                profile.getProfileImageUrl(),
                workoutStartedAts.size(),
                weeklyStreak(workoutStartedAts, now),
                followerCount,
                followingCount,
                followedByMe);
    }

    private static int weeklyStreak(List<Instant> workoutStartedAts, Instant now) {
        Set<LocalDate> workoutWeeks = workoutStartedAts.stream()
                .map(startedAt -> LocalDate.ofInstant(startedAt, KST).with(DayOfWeek.MONDAY))
                .collect(toUnmodifiableSet());
        LocalDate week = LocalDate.ofInstant(now, KST).with(DayOfWeek.MONDAY);
        if (!workoutWeeks.contains(week)) {
            week = week.minusWeeks(1);
        }

        int streak = 0;
        while (workoutWeeks.contains(week)) {
            streak++;
            week = week.minusWeeks(1);
        }
        return streak;
    }
}
