package com.fitset.admin.user.usecase;

import com.fitset.core.domain.auth.AuthProvider;
import com.fitset.core.domain.auth.SocialUser;
import com.fitset.core.domain.auth.repository.UserRepository;
import com.fitset.core.domain.report.repository.ReportRepository;
import com.fitset.core.domain.social.repository.FeedRepository;
import com.fitset.core.domain.social.repository.FollowRepository;
import com.fitset.core.domain.user.Gender;
import com.fitset.core.domain.user.Level;
import com.fitset.core.domain.user.WorkoutGoal;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import com.fitset.core.domain.workout.repository.WorkoutRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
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
            Profile profile,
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

    public Output execute(Input input) {
        SocialUser user = userRepository.getById(input.userId());
        long workoutCount = workoutRepository.countByUserIdAndDeletedAtIsNull(input.userId());
        long feedCount = feedRepository.countByUserId(input.userId());
        long followerCount = followRepository.countByFolloweeId(input.userId());
        long followingCount = followRepository.countByFollowerId(input.userId());
        long reportedCount = reportRepository.countByTargetUserId(input.userId());
        Output.Profile profile = userProfileRepository.findByUserId(input.userId())
                .map(found -> new Output.Profile(
                        found.getNickname(),
                        found.getProfileImageUrl(),
                        found.getGender(),
                        found.getBirthDate(),
                        found.getHeight(),
                        found.getWorkoutGoal(),
                        found.getLevel()))
                .orElse(null);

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
}
