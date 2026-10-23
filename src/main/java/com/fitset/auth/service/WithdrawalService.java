package com.fitset.auth.service;

import com.fitset.auth.client.KakaoUnlinkClient;
import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.SocialUser;
import com.fitset.auth.repository.RefreshTokenRepository;
import com.fitset.auth.repository.UserConsentRepository;
import com.fitset.auth.repository.UserRepository;
import com.fitset.notification.repository.NotificationRepository;
import com.fitset.notification.repository.PushTokenRepository;
import com.fitset.social.repository.BlockRepository;
import com.fitset.social.repository.FeedCommentLikeRepository;
import com.fitset.social.repository.FeedCommentRepository;
import com.fitset.social.repository.FeedLikeRepository;
import com.fitset.social.repository.FeedRepository;
import com.fitset.social.repository.FollowRepository;
import com.fitset.user.repository.BodyWeightHistoryRepository;
import com.fitset.user.repository.UserAvoidedMuscleRepository;
import com.fitset.user.repository.UserFavoriteExerciseRepository;
import com.fitset.user.repository.UserProfileRepository;
import com.fitset.user.repository.UserSettingRepository;
import com.fitset.workout.repository.WorkoutHeartRateRepository;
import com.fitset.workout.repository.WorkoutRepository;
import com.fitset.workouttemplate.repository.WorkoutTemplateRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class WithdrawalService {

    private final NotificationRepository notificationRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final FollowRepository followRepository;
    private final BlockRepository blockRepository;
    private final FeedRepository feedRepository;
    private final WorkoutHeartRateRepository workoutHeartRateRepository;
    private final WorkoutRepository workoutRepository;
    private final WorkoutTemplateRepository workoutTemplateRepository;
    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;
    private final UserAvoidedMuscleRepository userAvoidedMuscleRepository;
    private final UserFavoriteExerciseRepository userFavoriteExerciseRepository;
    private final UserSettingRepository userSettingRepository;
    private final UserProfileRepository userProfileRepository;
    private final PushTokenRepository pushTokenRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserConsentRepository userConsentRepository;
    private final UserRepository userRepository;
    private final KakaoUnlinkClient kakaoUnlinkClient;

    public void withdraw(UUID loginUserId) {
        Optional<SocialUser> user = userRepository.findById(loginUserId);
        notificationRepository.deleteAllInvolvingUser(loginUserId);
        feedCommentLikeRepository.deleteAllInvolvingUser(loginUserId);
        feedCommentRepository.deleteAllInvolvingUser(loginUserId);
        feedLikeRepository.deleteAllInvolvingUser(loginUserId);
        followRepository.deleteAllInvolvingUser(loginUserId);
        blockRepository.deleteAllInvolvingUser(loginUserId);
        feedRepository.deleteAllByUserId(loginUserId);
        workoutHeartRateRepository.deleteAllByUserId(loginUserId);
        workoutRepository.deleteAllByUserId(loginUserId);
        workoutTemplateRepository.deleteAllByUserId(loginUserId);
        bodyWeightHistoryRepository.deleteAllByUserId(loginUserId);
        userAvoidedMuscleRepository.deleteAllByUserId(loginUserId);
        userFavoriteExerciseRepository.deleteAllByUserId(loginUserId);
        userSettingRepository.deleteByUserId(loginUserId);
        userProfileRepository.deleteByUserId(loginUserId);
        pushTokenRepository.deleteAllByUserId(loginUserId);
        refreshTokenRepository.deleteByUserId(loginUserId);
        userConsentRepository.deleteAllByUserId(loginUserId);
        userRepository.deleteById(loginUserId);
        user.filter(socialUser -> socialUser.getProvider() == AuthProvider.KAKAO)
                .ifPresent(socialUser -> kakaoUnlinkClient.unlink(socialUser.getProviderUserId()));
    }
}
