package com.fitset.api.social.usecase;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.social.service.UserReachabilityService;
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

        private static final ZoneId KST = ZoneId.of("Asia/Seoul");

        public static Output of(
                UserProfile profile,
                List<Instant> workoutStartedAts,
                Instant now,
                long followerCount,
                long followingCount,
                boolean followedByMe
        ) {
            return new Output(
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

    public Output execute(Input input) {
        UserProfile profile = userReachabilityService.getReachableProfile(input.loginUserId(), input.userId());

        return Output.of(
                profile,
                workoutRepository.findStartedAtByUserId(input.userId()),
                Instant.now(),
                followRepository.countByFolloweeId(input.userId()),
                followRepository.countByFollowerId(input.userId()),
                followRepository.existsByFollowerIdAndFolloweeId(input.loginUserId(), input.userId()));
    }
}
