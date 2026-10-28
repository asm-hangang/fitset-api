package com.fitset.api.social.member;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.social.member.service.UserReachabilityService;
import com.fitset.core.domain.social.repository.FollowRepository;
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.workout.repository.WorkoutRepository;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetSocialProfileUseCase {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private final FollowRepository followRepository;
    private final WorkoutRepository workoutRepository;
    private final UserReachabilityService userReachabilityService;

    public record Input(
            UUID loginUserId,
            UUID userId
    ) {
    }

    public record Output(
            UUID userId,
            String nickname,
            String profileImageUrl,
            long workoutCount,
            int weeklyStreak,
            long followerCount,
            long followingCount,
            boolean followedByMe
    ) {
    }

    public Output execute(Input input) {
        UserProfile profile = userReachabilityService.getReachableProfile(input.loginUserId(), input.userId());
        List<Instant> workoutStartedAts = workoutRepository.findStartedAtByUserId(input.userId());
        Instant now = Instant.now();
        long followerCount = followRepository.countByFolloweeId(input.userId());
        long followingCount = followRepository.countByFollowerId(input.userId());
        boolean followedByMe = followRepository.existsByFollowerIdAndFolloweeId(input.loginUserId(), input.userId());
        int weeklyStreak = weeklyStreak(workoutStartedAts, now);

        return new Output(
                profile.getUserId(),
                profile.getNickname(),
                profile.getProfileImageUrl(),
                workoutStartedAts.size(),
                weeklyStreak,
                followerCount,
                followingCount,
                followedByMe);
    }

    static int weeklyStreak(List<Instant> workoutStartedAts, Instant now) {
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
