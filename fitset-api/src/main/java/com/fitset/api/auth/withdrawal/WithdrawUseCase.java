package com.fitset.api.auth.withdrawal;

import com.fitset.core.domain.auth.account.AuthProvider;
import com.fitset.core.domain.auth.account.SocialUser;
import com.fitset.core.domain.auth.account.UserRepository;
import com.fitset.core.domain.auth.consent.UserConsentRepository;
import com.fitset.core.domain.auth.token.AppleToken;
import com.fitset.core.domain.auth.token.AppleTokenRepository;
import com.fitset.core.domain.auth.token.RefreshTokenRepository;
import com.fitset.core.domain.notification.NotificationRepository;
import com.fitset.core.domain.notification.PushTokenRepository;
import com.fitset.core.domain.routine.RoutineRepository;
import com.fitset.core.domain.social.block.BlockRepository;
import com.fitset.core.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.FeedLikeRepository;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.social.follow.FollowRepository;
import com.fitset.core.domain.user.body.BodyWeightHistoryRepository;
import com.fitset.core.domain.user.option.UserAvoidedMuscleRepository;
import com.fitset.core.domain.user.option.UserSettingRepository;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.workout.WorkoutHeartRateRepository;
import com.fitset.core.domain.workout.WorkoutRepository;
import com.fitset.core.infra.oauth.AppleTokenClient;
import com.fitset.core.infra.oauth.KakaoUnlinkClient;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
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

    @Transactional
    public void execute(Input input) {
        UUID userId = input.loginUserId();
        Optional<SocialUser> user = userRepository.findById(userId);
        Optional<AppleToken> appleToken = appleTokenRepository.findByUserId(userId);

        deleteAllDataOf(userId);

        user.ifPresent(this::unlinkIfKakao);
        appleToken.ifPresent(token -> appleTokenClient.revoke(token.getRefreshToken()));
    }

    private void deleteAllDataOf(UUID userId) {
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
    }

    private void unlinkIfKakao(SocialUser user) {
        if (user.getProvider() == AuthProvider.KAKAO) {
            kakaoUnlinkClient.unlink(user.getProviderUserId());
        }
    }
}
