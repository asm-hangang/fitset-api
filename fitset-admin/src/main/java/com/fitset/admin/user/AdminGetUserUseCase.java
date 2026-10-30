package com.fitset.admin.user;

import com.fitset.core.domain.auth.account.AuthProvider;
import com.fitset.core.domain.auth.account.SocialUser;
import com.fitset.core.domain.auth.account.UserRepository;
import com.fitset.core.domain.report.ReportRepository;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.social.follow.FollowRepository;
import com.fitset.core.domain.user.profile.Gender;
import com.fitset.core.domain.user.profile.Level;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.user.profile.WorkoutGoal;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminGetUserUseCase {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final WorkoutRepository workoutRepository;
    private final FeedRepository feedRepository;
    private final FollowRepository followRepository;
    private final ReportRepository reportRepository;

    public record Input(
            UUID userId
    ) {
    }

    public record Output(
            UUID id,
            AuthProvider provider,
            String email,
            Instant createdAt,
            @Nullable Profile profile,
            long workoutCount,
            long feedCount,
            long followerCount,
            long followingCount,
            long reportedCount
    ) {

        public record Profile(
                String nickname,
                String profileImageUrl,
                Gender gender,
                LocalDate birthDate,
                BigDecimal height,
                WorkoutGoal workoutGoal,
                Level level
        ) {
        }
    }

    @Transactional(readOnly = true)
    public Output execute(Input input) {
        SocialUser user = userRepository.getById(input.userId());

        long workoutCount = workoutRepository.countByUserIdAndDeletedAtIsNull(input.userId());
        long feedCount = feedRepository.countByUserId(input.userId());
        long followerCount = followRepository.countByFolloweeId(input.userId());
        long followingCount = followRepository.countByFollowerId(input.userId());
        long reportedCount = reportRepository.countByTargetUserId(input.userId());

        Output.@Nullable Profile profile = profileOf(input.userId());

        return new Output(
                user.getId(),
                user.getProvider(),
                user.getEmail(),
                user.getCreatedAt(),
                profile,
                workoutCount,
                feedCount,
                followerCount,
                followingCount,
                reportedCount);
    }

    private Output.@Nullable Profile profileOf(UUID userId) {
        return userProfileRepository.findByUserId(userId)
                .map(found -> new Output.Profile(
                        found.getNickname(),
                        found.getProfileImageUrl(),
                        found.getGender(),
                        found.getBirthDate(),
                        found.getHeight(),
                        found.getWorkoutGoal(),
                        found.getLevel()))
                .orElse(null);
    }
}
