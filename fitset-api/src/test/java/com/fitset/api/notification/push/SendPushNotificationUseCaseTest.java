package com.fitset.api.notification.push;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.core.domain.fixture.notification.NotificationFixture;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.notification.Notification;
import com.fitset.core.domain.notification.PushToken;
import com.fitset.core.domain.notification.PushTokenRepository;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.social.follow.Follow;
import com.fitset.core.domain.user.option.UserSetting;
import com.fitset.core.domain.user.option.UserSettingRepository;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.infra.firebase.FcmClient;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SendPushNotificationUseCaseTest {

    @Mock UserSettingRepository userSettingRepository;
    @Mock PushTokenRepository pushTokenRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) UserProfileRepository userProfileRepository;
    @Mock FeedRepository feedRepository;
    @Mock FeedCommentRepository feedCommentRepository;
    @Mock FcmClient fcmClient;
    @InjectMocks SendPushNotificationUseCase sendPushNotificationUseCase;

    private final UUID follower = UUID.randomUUID();
    private final UUID followee = UUID.randomUUID();
    private final Notification notification =
            NotificationFixture.withId(Notification.follow(new Follow(follower, followee)));

    @Nested
    class 사용자는_받은_소셜_알림을_푸시로_받는다 {

        @Test
        void 팔로우_알림을_꺼_두면_팔로우_알림을_보내지_않는다() {
            // given
            UserSetting setting = UserSetting.defaultOf(followee);
            setting.apply(true, true, true, false, 90);
            given(userSettingRepository.findByUserId(followee)).willReturn(Optional.of(setting));

            // when
            sendPushNotificationUseCase.execute(notification);

            // then
            verifyNoInteractions(pushTokenRepository, fcmClient);
        }

        @Test
        void 등록된_기기가_없으면_보내지_않는다() {
            // given
            given(userSettingRepository.findByUserId(followee)).willReturn(Optional.empty());
            given(pushTokenRepository.findAllByUserId(followee)).willReturn(List.of());

            // when
            sendPushNotificationUseCase.execute(notification);

            // then
            verifyNoInteractions(fcmClient);
            verify(pushTokenRepository, never()).deleteAllByTokenIn(anyList());
        }

        @Test
        void 설정이_없으면_기본값대로_모든_기기에_보내고_무효_토큰은_지운다() {
            // given
            given(userSettingRepository.findByUserId(followee)).willReturn(Optional.empty());
            given(pushTokenRepository.findAllByUserId(followee)).willReturn(List.of(
                    new PushToken(followee, "alive"),
                    new PushToken(followee, "dead")));
            given(userProfileRepository.findByUserId(follower))
                    .willReturn(Optional.of(UserProfileFixture.profile(follower)));
            given(fcmClient.send(any(), any(), any(), any())).willReturn(List.of("dead"));

            // when
            sendPushNotificationUseCase.execute(notification);

            // then
            verify(fcmClient).send(eq(List.of("alive", "dead")), any(), any(), any());
            verify(pushTokenRepository).deleteAllByTokenIn(List.of("dead"));
        }
    }
}
