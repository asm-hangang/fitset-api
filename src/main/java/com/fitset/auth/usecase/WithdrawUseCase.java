package com.fitset.auth.usecase;

import com.fitset.auth.client.AppleTokenClient;
import com.fitset.auth.client.KakaoUnlinkClient;
import com.fitset.auth.domain.AppleToken;
import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.SocialUser;
import com.fitset.auth.repository.AppleTokenRepository;
import com.fitset.auth.repository.RefreshTokenRepository;
import com.fitset.auth.repository.UserConsentRepository;
import com.fitset.auth.repository.UserRepository;
import com.fitset.notification.repository.NotificationRepository;
import com.fitset.notification.repository.PushTokenRepository;
import com.fitset.routine.repository.RoutineRepository;
import com.fitset.social.repository.BlockRepository;
import com.fitset.social.repository.FeedCommentLikeRepository;
import com.fitset.social.repository.FeedCommentRepository;
import com.fitset.social.repository.FeedLikeRepository;
import com.fitset.social.repository.FeedRepository;
import com.fitset.social.repository.FollowRepository;
import com.fitset.user.repository.BodyWeightHistoryRepository;
import com.fitset.user.repository.UserAvoidedMuscleRepository;
import com.fitset.user.repository.UserProfileRepository;
import com.fitset.user.repository.UserSettingRepository;
import com.fitset.workout.repository.WorkoutHeartRateRepository;
import com.fitset.workout.repository.WorkoutRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class WithdrawUseCase {

    private final NotificationRepository notificationRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final FollowRepository followRepository;
    private final BlockRepository blockRepository;
    private final FeedRepository feedRepository;
    private final WorkoutHeartRateRepository workoutHeartRateRepository;
    private final WorkoutRepository workoutRepository;
    private final RoutineRepository routineRepository;
    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;
    private final UserAvoidedMuscleRepository userAvoidedMuscleRepository;
    private final UserSettingRepository userSettingRepository;
    private final UserProfileRepository userProfileRepository;
    private final PushTokenRepository pushTokenRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AppleTokenRepository appleTokenRepository;
    private final UserConsentRepository userConsentRepository;
    private final UserRepository userRepository;
    private final KakaoUnlinkClient kakaoUnlinkClient;
    private final AppleTokenClient appleTokenClient;

    public record Input(
            UUID loginUserId
    ) {
    }

    public void execute(Input input) {
        UUID userId = input.loginUserId();
        Optional<SocialUser> user = userRepository.findById(userId);
        Optional<AppleToken> appleToken = appleTokenRepository.findByUserId(userId);
        notificationRepository.deleteAllInvolvingUser(userId);
        feedCommentLikeRepository.deleteAllInvolvingUser(userId);
        feedCommentRepository.deleteAllInvolvingUser(userId);
        feedLikeRepository.deleteAllInvolvingUser(userId);
        followRepository.deleteAllInvolvingUser(userId);
        blockRepository.deleteAllInvolvingUser(userId);
        feedRepository.deleteAllByUserId(userId);
        workoutHeartRateRepository.deleteAllByUserId(userId);
        workoutRepository.deleteAllByUserId(userId);
        routineRepository.deleteAllByUserId(userId);
        bodyWeightHistoryRepository.deleteAllByUserId(userId);
        userAvoidedMuscleRepository.deleteAllByUserId(userId);
        userSettingRepository.deleteByUserId(userId);
        userProfileRepository.deleteByUserId(userId);
        pushTokenRepository.deleteAllByUserId(userId);
        refreshTokenRepository.deleteByUserId(userId);
        appleTokenRepository.deleteByUserId(userId);
        userConsentRepository.deleteAllByUserId(userId);
        userRepository.deleteById(userId);
        user.filter(socialUser -> socialUser.getProvider() == AuthProvider.KAKAO)
                .ifPresent(socialUser -> kakaoUnlinkClient.unlink(socialUser.getProviderUserId()));
        appleToken.ifPresent(token -> appleTokenClient.revoke(token.getRefreshToken()));
    }
}
