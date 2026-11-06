package com.fitset.domain.auth.account;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.domain.auth.consent.UserConsentRepository;
import com.fitset.domain.auth.token.AppleToken;
import com.fitset.domain.auth.token.AppleTokenRepository;
import com.fitset.domain.auth.token.RefreshTokenRepository;
import com.fitset.domain.notification.NotificationRepository;
import com.fitset.domain.notification.PushTokenRepository;
import com.fitset.domain.social.block.BlockRepository;
import com.fitset.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.domain.FeedChangedEvent;
import com.fitset.domain.social.feed.domain.FeedCount;
import com.fitset.domain.social.feed.domain.FeedReaction;
import com.fitset.domain.social.feed.domain.FeedReactionChangedEvent;
import com.fitset.domain.social.feed.repository.FeedLikeRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.social.follow.FollowRepository;
import com.fitset.domain.training.routine.RoutineRepository;
import com.fitset.domain.training.workout.repository.WorkoutHeartRateRepository;
import com.fitset.domain.training.workout.repository.WorkoutRepository;
import com.fitset.domain.user.body.BodyWeightHistoryRepository;
import com.fitset.domain.user.option.UserAvoidedMuscleRepository;
import com.fitset.domain.user.option.UserSettingRepository;
import com.fitset.domain.user.profile.UserProfileChangedEvent;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.fixture.user.UserFixture;
import com.fitset.global.infra.oauth.AppleTokenClient;
import com.fitset.global.infra.oauth.KakaoUnlinkClient;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
@DisplayName("탈퇴 서비스")
class WithdrawalServiceTest {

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
    @Mock ApplicationEventPublisher eventPublisher;
    @InjectMocks WithdrawalService withdrawalService;

    private final UUID userId = UUID.randomUUID();

    @Nested
    @DisplayName("탈퇴할 때")
    class Withdraw {

        @Test
        @DisplayName("사용자가 남긴 모든 데이터를 지우고 계정을 삭제한다")
        void deletesAllUserDataAndAccount() {
            given(userRepository.findById(userId)).willReturn(Optional.of(UserFixture.userEntity()));

            withdrawalService.withdraw(userId);

            verify(notificationRepository).deleteAllInvolvingUser(userId);
            verify(feedCommentLikeRepository).deleteAllInvolvingUser(userId);
            verify(feedCommentRepository).deleteAllInvolvingUser(userId);
            verify(feedLikeRepository).deleteAllInvolvingUser(userId);
            InOrder followOrder = inOrder(userProfileRepository, followRepository);
            followOrder.verify(userProfileRepository).subtractFollowerCountOfFolloweesOf(userId);
            followOrder.verify(followRepository).deleteAllInvolvingUser(userId);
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
        @DisplayName("지운 피드의 카드와 작성자 캐시를 무효화하는 이벤트를 발행한다")
        void publishesCacheInvalidationEvents() {
            List<UUID> feedIds = List.of(UUID.randomUUID());
            given(feedRepository.findIdsByUserId(userId)).willReturn(feedIds);

            withdrawalService.withdraw(userId);

            verify(eventPublisher).publishEvent(new FeedChangedEvent(feedIds));
            verify(eventPublisher).publishEvent(new UserProfileChangedEvent(userId));
        }

        @Test
        @DisplayName("남의 피드에 남긴 좋아요·댓글만큼 그 피드의 반응 수를 줄이는 이벤트를 발행한다")
        void publishesReactionDecrements() {
            UUID likedFeed = UUID.randomUUID();
            UUID commentedFeed = UUID.randomUUID();
            given(feedLikeRepository.findFeedIdsLikedBy(userId)).willReturn(List.of(likedFeed));
            given(feedCommentRepository.countAllByUserIdGroupByFeedId(userId)).willReturn(List.of(new FeedCount(commentedFeed, 3)));

            withdrawalService.withdraw(userId);

            verify(eventPublisher).publishEvent(new FeedReactionChangedEvent(likedFeed, FeedReaction.LIKE, -1));
            verify(eventPublisher).publishEvent(new FeedReactionChangedEvent(commentedFeed, FeedReaction.COMMENT, -3));
        }

        @Test
        @DisplayName("카카오 계정이면 카카오 연결도 끊는다")
        void unlinksKakaoWhenKakaoAccount() {
            SocialUser kakaoUser = new SocialUser(AuthProvider.KAKAO, "kakao-123", "user@example.com");
            given(userRepository.findById(userId)).willReturn(Optional.of(kakaoUser));

            withdrawalService.withdraw(userId);

            verify(kakaoUnlinkClient).unlink("kakao-123");
        }

        @Test
        @DisplayName("카카오 계정이 아니면 카카오 연결 끊기를 호출하지 않는다")
        void skipsKakaoUnlinkWhenNotKakao() {
            SocialUser appleUser = new SocialUser(AuthProvider.APPLE, "apple-123", "user@example.com");
            given(userRepository.findById(userId)).willReturn(Optional.of(appleUser));

            withdrawalService.withdraw(userId);

            verify(kakaoUnlinkClient, never()).unlink(any());
        }

        @Test
        @DisplayName("계정이 이미 없어도 남은 데이터는 지우고 연결 끊기는 하지 않는다")
        void deletesRemainingDataWithoutUnlinkWhenAccountMissing() {
            given(userRepository.findById(userId)).willReturn(Optional.empty());

            withdrawalService.withdraw(userId);

            verify(userRepository).deleteById(userId);
            verify(kakaoUnlinkClient, never()).unlink(any());
        }

        @Test
        @DisplayName("애플 refresh token 을 보관하고 있으면 revoke 하고 지운다")
        void revokesAndDeletesAppleToken() {
            given(userRepository.findById(userId))
                    .willReturn(Optional.of(new SocialUser(AuthProvider.APPLE, "apple-123", "user@example.com")));
            given(appleTokenRepository.findByUserId(userId)).willReturn(Optional.of(new AppleToken(userId, "apple-refresh")));

            withdrawalService.withdraw(userId);

            verify(appleTokenClient).revoke("apple-refresh");
            verify(appleTokenRepository).deleteByUserId(userId);
        }

        @Test
        @DisplayName("보관한 애플 토큰이 없으면 revoke 를 부르지 않는다")
        void skipsAppleRevokeWhenNoToken() {
            given(userRepository.findById(userId))
                    .willReturn(Optional.of(new SocialUser(AuthProvider.APPLE, "apple-123", "user@example.com")));
            given(appleTokenRepository.findByUserId(userId)).willReturn(Optional.empty());

            withdrawalService.withdraw(userId);

            verify(appleTokenClient, never()).revoke(any());
        }
    }
}
