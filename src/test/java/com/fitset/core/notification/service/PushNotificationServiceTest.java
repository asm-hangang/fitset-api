package com.fitset.core.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.core.notification.domain.Notification;
import com.fitset.core.notification.domain.PushMessage;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.Follow;
import com.fitset.core.social.service.CommentService;
import com.fitset.core.social.service.FeedService;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.user.domain.UserSetting;
import com.fitset.core.user.service.ProfileService;
import com.fitset.core.user.service.UserPreferenceService;
import com.fitset.fixture.notification.NotificationFixture;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.user.UserProfileFixture;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("푸시 서비스")
class PushNotificationServiceTest {

    @Mock
    PushService pushService;

    @Mock
    UserPreferenceService userPreferenceService;

    @Mock
    ProfileService profileService;

    @Mock
    FeedService feedService;

    @Mock
    CommentService commentService;

    @InjectMocks
    PushNotificationService pushNotificationService;

    @Nested
    @DisplayName("푸시를 보낼 때")
    class SendPushNotification {

        private final UUID follower = UUID.randomUUID();
        private final UUID followee = UUID.randomUUID();
        private final Notification notification =
                NotificationFixture.withId(Notification.follow(new Follow(follower, followee)));

        @Test
        @DisplayName("팔로우 알림을 꺼 두면 보내지 않는다")
        void skipsWhenNotificationDisabled() {
            UserSetting setting = UserSetting.defaultOf(followee);
            setting.updatePreferences(true, true, true, false, 90);
            given(userPreferenceService.getUserSettingOrDefault(followee)).willReturn(setting);

            pushNotificationService.sendPushNotification(notification);

            verifyNoInteractions(pushService, profileService);
        }

        @Test
        @DisplayName("등록된 기기가 없으면 보내지 않는다")
        void skipsWhenNoDevice() {
            given(userPreferenceService.getUserSettingOrDefault(followee)).willReturn(UserSetting.defaultOf(followee));
            given(pushService.getTokens(followee)).willReturn(List.of());

            pushNotificationService.sendPushNotification(notification);

            verify(pushService, never()).send(anyList(), any());
            verify(pushService, never()).deleteTokens(anyList());
        }

        @Test
        @DisplayName("모든 기기에 보내고 무효 토큰이 있으면 지운다")
        void sendsToAllAndDeletesInvalidTokens() {
            given(userPreferenceService.getUserSettingOrDefault(followee)).willReturn(UserSetting.defaultOf(followee));
            given(pushService.getTokens(followee)).willReturn(List.of("alive", "dead"));
            given(profileService.findByUserId(follower)).willReturn(UserProfileFixture.profile(follower));
            given(pushService.send(eq(List.of("alive", "dead")), any())).willReturn(List.of("dead"));

            pushNotificationService.sendPushNotification(notification);

            verify(pushService).send(eq(List.of("alive", "dead")), any());
            verify(pushService).deleteTokens(List.of("dead"));
        }

        @Test
        @DisplayName("푸시를 보내기 전에 반응한 사용자가 탈퇴했으면 보내지 않는다")
        void skipsWithdrawnActor() {
            enablePush();
            given(profileService.findByUserId(follower)).willReturn(null);

            pushNotificationService.sendPushNotification(notification);

            verify(pushService, never()).send(anyList(), any());
        }

        @Test
        @DisplayName("응원한 피드가 삭제됐으면 보내지 않는다")
        void skipsDeletedFeed() {
            Feed feed = FeedFixture.benchFeed(FeedFixture.benchWorkout(followee));
            Notification like = NotificationFixture.withId(Notification.feedLike(feed, follower));
            enablePush();
            given(profileService.findByUserId(follower)).willReturn(UserProfileFixture.profile(follower));
            given(feedService.findById(feed.getId())).willReturn(null);

            pushNotificationService.sendPushNotification(like);

            verify(pushService, never()).send(anyList(), any());
        }

        @Test
        @DisplayName("작성한 댓글이 삭제됐으면 보내지 않는다")
        void skipsDeletedComment() {
            Feed feed = FeedFixture.benchFeed(FeedFixture.benchWorkout(followee));
            FeedComment comment = new FeedComment(feed.getId(), follower, FeedFixture.COMMENT_CONTENT);
            ReflectionTestUtils.setField(comment, "id", UUID.randomUUID());
            Notification created = NotificationFixture.withId(Notification.comment(feed, comment));
            enablePush();
            given(profileService.findByUserId(follower)).willReturn(UserProfileFixture.profile(follower));
            given(feedService.findById(feed.getId())).willReturn(feed);
            given(commentService.findById(comment.getId())).willReturn(null);

            pushNotificationService.sendPushNotification(created);

            verify(pushService, never()).send(anyList(), any());
        }

        private void enablePush() {
            given(userPreferenceService.getUserSettingOrDefault(followee)).willReturn(UserSetting.defaultOf(followee));
            given(pushService.getTokens(followee)).willReturn(List.of("alive"));
        }

        @Test
        @DisplayName("피드 좋아요 알림이면 피드 제목을 담아 푸시를 보낸다")
        void sendsFeedTitleForFeedNotification() {
            Workout workout = FeedFixture.benchWorkout(followee);
            Feed feed = FeedFixture.benchFeed(workout);
            ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());
            Notification feedLikeNotification = NotificationFixture.withId(Notification.feedLike(feed, follower));

            given(userPreferenceService.getUserSettingOrDefault(followee)).willReturn(UserSetting.defaultOf(followee));
            given(pushService.getTokens(followee)).willReturn(List.of("alive"));
            given(profileService.findByUserId(follower)).willReturn(UserProfileFixture.profile(follower));
            given(feedService.findById(feed.getId())).willReturn(feed);
            given(pushService.send(eq(List.of("alive")), any())).willReturn(List.of());

            pushNotificationService.sendPushNotification(feedLikeNotification);

            ArgumentCaptor<PushMessage> message = ArgumentCaptor.forClass(PushMessage.class);
            verify(pushService).send(eq(List.of("alive")), message.capture());
            assertThat(message.getValue().body()).startsWith(FeedFixture.BENCH_FEED_TITLE);
            verify(pushService, never()).deleteTokens(anyList());
        }
    }
}
