package com.fitset.admin.user.usecase;

import com.fitset.admin.user.usecase.output.ProfileOutput;
import com.fitset.core.domain.auth.AuthProvider;
import com.fitset.core.domain.auth.SocialUser;
import com.fitset.core.domain.auth.repository.UserRepository;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.report.repository.ReportRepository;
import com.fitset.core.domain.social.repository.FeedRepository;
import com.fitset.core.domain.social.repository.FollowRepository;
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import com.fitset.core.domain.workout.repository.WorkoutRepository;
import java.time.Instant;
import java.util.Optional;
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
            ProfileOutput profile,
            long workoutCount,
            long feedCount,
            long followerCount,
            long followingCount,
            long reportedCount
    ) {

        static Output of(
                SocialUser user,
                Optional<UserProfile> profile,
                long workoutCount,
                long feedCount,
                long followerCount,
                long followingCount,
                long reportedCount
        ) {
            return new Output(
                    user.getId(),
                    user.getProvider(),
                    user.getEmail(),
                    user.getCreatedAt(),
                    profile.map(ProfileOutput::of).orElse(null),
                    workoutCount,
                    feedCount,
                    followerCount,
                    followingCount,
                    reportedCount);
        }
    }

    public Output execute(Input input) {
        SocialUser user = userRepository.findById(input.userId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND));

        return Output.of(
                user,
                userProfileRepository.findByUserId(input.userId()),
                workoutRepository.countByUserIdAndDeletedAtIsNull(input.userId()),
                feedRepository.countByUserId(input.userId()),
                followRepository.countByFolloweeId(input.userId()),
                followRepository.countByFollowerId(input.userId()),
                reportRepository.countByTargetUserId(input.userId()));
    }
}
