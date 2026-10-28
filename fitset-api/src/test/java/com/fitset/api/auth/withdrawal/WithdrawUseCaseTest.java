package com.fitset.api.auth.withdrawal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.domain.auth.AppleToken;
import com.fitset.core.domain.auth.AuthProvider;
import com.fitset.core.domain.auth.SocialUser;
import com.fitset.core.domain.auth.repository.AppleTokenRepository;
import com.fitset.core.domain.auth.repository.RefreshTokenRepository;
import com.fitset.core.domain.auth.repository.UserConsentRepository;
import com.fitset.core.domain.auth.repository.UserRepository;
import com.fitset.core.domain.fixture.user.UserFixture;
import com.fitset.core.domain.notification.repository.NotificationRepository;
import com.fitset.core.domain.notification.repository.PushTokenRepository;
import com.fitset.core.domain.routine.repository.RoutineRepository;
import com.fitset.core.domain.social.repository.BlockRepository;
import com.fitset.core.domain.social.repository.FeedCommentLikeRepository;
import com.fitset.core.domain.social.repository.FeedCommentRepository;
import com.fitset.core.domain.social.repository.FeedLikeRepository;
import com.fitset.core.domain.social.repository.FeedRepository;
import com.fitset.core.domain.social.repository.FollowRepository;
import com.fitset.core.domain.user.repository.BodyWeightHistoryRepository;
import com.fitset.core.domain.user.repository.UserAvoidedMuscleRepository;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import com.fitset.core.domain.user.repository.UserSettingRepository;
import com.fitset.core.domain.workout.repository.WorkoutHeartRateRepository;
import com.fitset.core.domain.workout.repository.WorkoutRepository;
import com.fitset.core.infra.oauth.AppleTokenClient;
import com.fitset.core.infra.oauth.KakaoUnlinkClient;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WithdrawUseCaseTest {

    @Mock NotificationRepository notificationRepository;
    @Mock FeedCommentLikeRepository feedCommentLikeRepository;
    @Mock FeedCommentRepository feedCommentRepository;
    @Mock FeedLikeRepository feedLikeRepository;
    @Mock FollowRepository followRepository;
    @Mock BlockRepository blockRepository;
    @Mock FeedRepository feedRepository;
    @Mock WorkoutHeartRateRepository workoutHeartRateRepository;
    @Mock WorkoutRepository workoutRepository;
    @Mock RoutineRepository routineRepository;
    @Mock BodyWeightHistoryRepository bodyWeightHistoryRepository;
    @Mock UserAvoidedMuscleRepository userAvoidedMuscleRepository;
    @Mock UserSettingRepository userSettingRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock PushTokenRepository pushTokenRepository;
    @Mock RefreshTokenRepository refreshTokenRepository;
    @Mock AppleTokenRepository appleTokenRepository;
    @Mock UserConsentRepository userConsentRepository;
    @Mock UserRepository userRepository;
    @Mock KakaoUnlinkClient kakaoUnlinkClient;
    @Mock AppleTokenClient appleTokenClient;

    @InjectMocks
    WithdrawUseCase withdrawUseCase;

    private final UUID userId = UUID.randomUUID();

    private void 탈퇴한다() {
        withdrawUseCase.execute(new WithdrawUseCase.Input(userId));
    }

    @Nested
    class 사용자는_탈퇴할_수_있다 {

        @Test
        void 사용자가_남긴_모든_데이터를_지우고_계정을_삭제한다() {
            given(userRepository.findById(userId)).willReturn(Optional.of(UserFixture.userEntity()));

            탈퇴한다();

            verify(notificationRepository).deleteAllInvolvingUser(userId);
            verify(feedCommentLikeRepository).deleteAllInvolvingUser(userId);
            verify(feedCommentRepository).deleteAllInvolvingUser(userId);
            verify(feedLikeRepository).deleteAllInvolvingUser(userId);
            verify(followRepository).deleteAllInvolvingUser(userId);
            verify(blockRepository).deleteAllInvolvingUser(userId);
            verify(feedRepository).deleteAllByUserId(userId);
            verify(workoutHeartRateRepository).deleteAllByUserId(userId);
            verify(workoutRepository).deleteAllByUserId(userId);
            verify(routineRepository).deleteAllByUserId(userId);
            verify(bodyWeightHistoryRepository).deleteAllByUserId(userId);
            verify(userAvoidedMuscleRepository).deleteAllByUserId(userId);
            verify(userSettingRepository).deleteByUserId(userId);
            verify(userProfileRepository).deleteByUserId(userId);
            verify(pushTokenRepository).deleteAllByUserId(userId);
            verify(refreshTokenRepository).deleteByUserId(userId);
            verify(userConsentRepository).deleteAllByUserId(userId);
            verify(userRepository).deleteById(userId);
        }

        @Test
        void 카카오_계정이면_카카오_연결도_끊는다() {
            SocialUser kakaoUser = new SocialUser(AuthProvider.KAKAO, "kakao-123", "user@example.com");
            given(userRepository.findById(userId)).willReturn(Optional.of(kakaoUser));

            탈퇴한다();

            verify(kakaoUnlinkClient).unlink("kakao-123");
        }

        @Test
        void 카카오_계정이_아니면_카카오_연결_끊기를_호출하지_않는다() {
            SocialUser appleUser = new SocialUser(AuthProvider.APPLE, "apple-123", "user@example.com");
            given(userRepository.findById(userId)).willReturn(Optional.of(appleUser));

            탈퇴한다();

            verify(kakaoUnlinkClient, never()).unlink(any());
        }

        @Test
        void 계정이_이미_없어도_남은_데이터는_지우고_연결_끊기는_하지_않는다() {
            given(userRepository.findById(userId)).willReturn(Optional.empty());

            탈퇴한다();

            verify(userRepository).deleteById(userId);
            verify(kakaoUnlinkClient, never()).unlink(any());
        }

        @Test
        void 애플_refresh_token_을_보관하고_있으면_revoke_하고_지운다() {
            given(userRepository.findById(userId))
                    .willReturn(Optional.of(new SocialUser(AuthProvider.APPLE, "apple-123", "user@example.com")));
            given(appleTokenRepository.findByUserId(userId)).willReturn(Optional.of(new AppleToken(userId, "apple-refresh")));

            탈퇴한다();

            verify(appleTokenClient).revoke("apple-refresh");
            verify(appleTokenRepository).deleteByUserId(userId);
        }

        @Test
        void 보관한_애플_토큰이_없으면_revoke_를_부르지_않는다() {
            given(userRepository.findById(userId))
                    .willReturn(Optional.of(new SocialUser(AuthProvider.APPLE, "apple-123", "user@example.com")));
            given(appleTokenRepository.findByUserId(userId)).willReturn(Optional.empty());

            탈퇴한다();

            verify(appleTokenClient, never()).revoke(any());
        }
    }
}
