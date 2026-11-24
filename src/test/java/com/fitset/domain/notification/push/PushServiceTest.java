package com.fitset.domain.notification.push;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.api.dto.RegisterPushTokenRequest;
import com.fitset.domain.exercise.ExerciseMuscleRepository;
import com.fitset.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.domain.notification.Notification;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.social.follow.Follow;
import com.fitset.domain.training.workout.repository.WorkoutRepository;
import com.fitset.domain.user.option.UserSetting;
import com.fitset.domain.user.option.UserSettingRepository;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.fixture.notification.NotificationFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.infra.firebase.FcmClient;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("푸시 서비스")
class PushServiceTest {

    private static final String TOKEN = "fcm-token";

    @Mock UserSettingRepository userSettingRepository;
    @Mock PushTokenRepository pushTokenRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) UserProfileRepository userProfileRepository;
    @Mock FeedRepository feedRepository;
    @Mock WorkoutRepository workoutRepository;
    @Mock ExerciseMuscleRepository exerciseMuscleRepository;
    @Mock MuscleCategoryRepository muscleCategoryRepository;
    @Mock FeedCommentRepository feedCommentRepository;
    @Mock FcmClient fcmClient;
    @InjectMocks PushService pushService;

    @Nested
    @DisplayName("푸시 토큰을 등록할 때")
    class RegisterPushToken {

        private final UUID loginUserId = UUID.randomUUID();

        @Test
        @DisplayName("처음 보는 토큰이면 본인 것으로 저장한다")
        void savesAsMineWhenNewToken() {
            given(pushTokenRepository.findByToken(TOKEN)).willReturn(Optional.empty());

            pushService.registerPushToken(loginUserId, new RegisterPushTokenRequest(TOKEN));

            ArgumentCaptor<PushToken> captor = ArgumentCaptor.forClass(PushToken.class);
            verify(pushTokenRepository).save(captor.capture());
            assertThat(captor.getValue().getUserId()).isEqualTo(loginUserId);
            assertThat(captor.getValue().getToken()).isEqualTo(TOKEN);
        }

        @Test
        @DisplayName("같은 토큰이 다른 사용자에게 있으면 본인에게 옮기고 새로 저장하지 않는다")
        void movesTokenWithoutSavingWhenOwnedByOther() {
            UUID previousOwner = UUID.randomUUID();
            PushToken existing = new PushToken(previousOwner, TOKEN);
            given(pushTokenRepository.findByToken(TOKEN)).willReturn(Optional.of(existing));

            pushService.registerPushToken(loginUserId, new RegisterPushTokenRequest(TOKEN));

            assertThat(existing.getUserId()).isEqualTo(loginUserId);
            verify(pushTokenRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("푸시를 보낼 때")
    class SendPushNotification {

        private final UUID follower = UUID.randomUUID();
        private final UUID followee = UUID.randomUUID();
        private final Notification notification =
                NotificationFixture.withId(Notification.follow(new Follow(follower, followee)));

        @Test
        @DisplayName("팔로우 알림을 꺼 두면 팔로우 알림을 보내지 않는다")
        void skipsFollowWhenFollowDisabled() {
            // given
            UserSetting setting = UserSetting.defaultOf(followee);
            setting.apply(true, true, true, false, 90);
            given(userSettingRepository.findByUserId(followee)).willReturn(Optional.of(setting));

            // when
            pushService.sendPushNotification(notification);

            // then
            verifyNoInteractions(pushTokenRepository, fcmClient);
        }

        @Test
        @DisplayName("등록된 기기가 없으면 보내지 않는다")
        void skipsWhenNoDevice() {
            // given
            given(userSettingRepository.findByUserId(followee)).willReturn(Optional.empty());
            given(pushTokenRepository.findAllByUserId(followee)).willReturn(List.of());

            // when
            pushService.sendPushNotification(notification);

            // then
            verifyNoInteractions(fcmClient);
            verify(pushTokenRepository, never()).deleteAllByTokenIn(anyList());
        }

        @Test
        @DisplayName("설정이 없으면 기본값대로 모든 기기에 보내고 무효 토큰은 지운다")
        void sendsToAllByDefaultAndDeletesInvalidTokens() {
            // given
            given(userSettingRepository.findByUserId(followee)).willReturn(Optional.empty());
            given(pushTokenRepository.findAllByUserId(followee)).willReturn(List.of(
                    new PushToken(followee, "alive"),
                    new PushToken(followee, "dead")));
            given(userProfileRepository.findByUserId(follower))
                    .willReturn(Optional.of(UserProfileFixture.profile(follower)));
            given(fcmClient.send(any(), any(), any(), any())).willReturn(List.of("dead"));

            // when
            pushService.sendPushNotification(notification);

            // then
            verify(fcmClient).send(eq(List.of("alive", "dead")), any(), any(), any());
            verify(pushTokenRepository).deleteAllByTokenIn(List.of("dead"));
        }
    }

    @Nested
    @DisplayName("푸시 토큰을 지울 때")
    class DeletePushTokens {

        @Test
        @DisplayName("로그아웃하거나 탈퇴한 사용자의 푸시 토큰을 모두 지운다")
        void deletesAllTokensOfUser() {
            UUID userId = UUID.randomUUID();

            pushService.deletePushTokens(userId);

            verify(pushTokenRepository).deleteAllByUserId(userId);
        }
    }
}
