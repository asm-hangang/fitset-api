package com.fitset.api.social.member;

import com.fitset.api.social.member.service.UserReachabilityService;
import com.fitset.core.domain.social.follow.FollowRepository;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.workout.WeeklyStreak;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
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
    }

    @Transactional(readOnly = true)
    public Output execute(Input input) {
        UserProfile profile = userReachabilityService.getReachableProfile(input.loginUserId(), input.userId());

        List<Instant> workoutStartedAts = workoutRepository.findStartedAtByUserId(input.userId());
        Instant now = Instant.now();
        WeeklyStreak weeklyStreak = WeeklyStreak.of(workoutStartedAts, now);

        long followerCount = followRepository.countByFolloweeId(input.userId());
        long followingCount = followRepository.countByFollowerId(input.userId());
        boolean followedByMe = followRepository.existsByFollowerIdAndFolloweeId(input.loginUserId(), input.userId());

        return new Output(
                profile.getUserId(),
                profile.getNickname(),
                profile.getProfileImageUrl(),
                workoutStartedAts.size(),
                weeklyStreak.weeks(),
                followerCount,
                followingCount,
                followedByMe);
    }
}
