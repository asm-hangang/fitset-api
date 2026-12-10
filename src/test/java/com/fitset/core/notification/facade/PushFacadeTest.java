package com.fitset.core.notification.facade;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.notification.domain.Notification;
import com.fitset.core.notification.service.PushService;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.Follow;
import com.fitset.core.social.service.CommentService;
import com.fitset.core.social.service.FeedService;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.core.user.domain.UserSetting;
import com.fitset.core.user.service.OptionService;
import com.fitset.core.user.service.ProfileService;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.fixture.notification.NotificationFixture;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.user.UserProfileFixture;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("푸시 파사드")
class PushFacadeTest {

    @Mock
    PushService pushService;

    @Mock
    OptionService optionService;

    @Mock
    ProfileService profileService;

    @Mock
    FeedService feedService;

    @Mock
    CommentService commentService;

    @Mock
    WorkoutService workoutService;

    @Mock
    ExerciseService exerciseService;

    @InjectMocks
    PushFacade pushFacade;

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
            setting.apply(true, true, true, false, 90);
            given(optionService.getUserSettingOrDefault(followee)).willReturn(setting);

            pushFacade.sendPushNotification(notification);

            verifyNoInteractions(pushService, profileService);
        }

        @Test
        @DisplayName("등록된 기기가 없으면 보내지 않는다")
        void skipsWhenNoDevice() {
            given(optionService.getUserSettingOrDefault(followee)).willReturn(UserSetting.defaultOf(followee));
            given(pushService.getTokens(followee)).willReturn(List.of());

            pushFacade.sendPushNotification(notification);

            verify(pushService, never()).send(anyList(), any());
            verify(pushService, never()).deleteTokens(anyList());
        }

        @Test
        @DisplayName("모든 기기에 보내고 무효 토큰이 있으면 지운다")
        void sendsToAllAndDeletesInvalidTokens() {
            given(optionService.getUserSettingOrDefault(followee)).willReturn(UserSetting.defaultOf(followee));
            given(pushService.getTokens(followee)).willReturn(List.of("alive", "dead"));
            given(profileService.getByUserId(follower)).willReturn(UserProfileFixture.profile(follower));
            given(pushService.send(eq(List.of("alive", "dead")), any())).willReturn(List.of("dead"));

            pushFacade.sendPushNotification(notification);

            verify(pushService).send(eq(List.of("alive", "dead")), any());
            verify(pushService).deleteTokens(List.of("dead"));
        }

        @Test
        @DisplayName("피드 좋아요 알림이면 피드 제목을 만들어 푸시를 보낸다")
        void buildsFeedTitleForFeedNotification() {
            Workout workout = FeedFixture.benchWorkout(followee);
            Feed feed = FeedFixture.benchFeed(workout);
            ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());
            Notification feedLikeNotification = NotificationFixture.withId(Notification.feedLike(feed, follower));
            UUID exerciseId = workout.exerciseIds().iterator().next();
            MuscleCategory chest = MuscleCategoryFixture.chestEntity(UUID.randomUUID());
            MuscleCategory triceps = MuscleCategoryFixture.tricepsEntity(UUID.randomUUID());

            given(optionService.getUserSettingOrDefault(followee)).willReturn(UserSetting.defaultOf(followee));
            given(pushService.getTokens(followee)).willReturn(List.of("alive"));
            given(profileService.getByUserId(follower)).willReturn(UserProfileFixture.profile(follower));
            given(feedService.findById(feed.getId())).willReturn(feed);
            given(workoutService.getWorkoutById(workout.getId())).willReturn(workout);
            given(exerciseService.getExerciseMusclesByExerciseIds(workout.exerciseIds()))
                    .willReturn(ExerciseMuscles.from(List.of(ExerciseFixture.withMuscles(
                            exerciseId, List.of(chest.getId()), List.of(triceps.getId())))));
            given(exerciseService.getMusclesByExerciseIds(workout.exerciseIds()))
                    .willReturn(List.of(chest, triceps));
            given(pushService.send(eq(List.of("alive")), any())).willReturn(List.of());

            pushFacade.sendPushNotification(feedLikeNotification);

            verify(pushService).send(eq(List.of("alive")), any());
            verify(pushService, never()).deleteTokens(anyList());
        }
    }

    @Nested
    @DisplayName("푸시 토큰을 지울 때")
    class DeletePushTokens {

        @Test
        @DisplayName("푸시 서비스에 위임한다")
        void delegatesToPushService() {
            UUID userId = UUID.randomUUID();

            pushFacade.deletePushTokens(userId);

            verify(pushService).deletePushTokens(userId);
        }
    }
}
