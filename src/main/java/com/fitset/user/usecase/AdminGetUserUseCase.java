package com.fitset.user.usecase;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.SocialUser;
import com.fitset.auth.repository.UserRepository;
import com.fitset.report.repository.ReportRepository;
import com.fitset.social.repository.FeedRepository;
import com.fitset.social.repository.FollowRepository;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.repository.UserProfileRepository;
import com.fitset.user.usecase.output.ProfileOutput;
import com.fitset.workout.repository.WorkoutRepository;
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
