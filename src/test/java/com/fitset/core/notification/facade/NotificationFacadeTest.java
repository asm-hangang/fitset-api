package com.fitset.core.notification.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.notification.domain.Notification;
import com.fitset.core.notification.domain.NotificationType;
import com.fitset.core.notification.dto.NotificationListResponse;
import com.fitset.core.notification.dto.UnreadNotificationCountResponse;
import com.fitset.core.notification.service.NotificationService;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.Follow;
import com.fitset.core.social.service.CommentService;
import com.fitset.core.social.service.FeedService;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.dto.CreateWorkoutRequest;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.core.user.service.ProfileService;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.fixture.notification.NotificationFixture;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.training.WorkoutFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.common.PageQuery;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("알림 파사드")
class NotificationFacadeTest {

    @Mock
    NotificationService notificationService;

    @Mock
    FeedService feedService;

    @Mock
    CommentService commentService;

    @Mock
    ProfileService profileService;

    @Mock
    WorkoutService workoutService;

    @Mock
    ExerciseService exerciseService;

    @InjectMocks
    NotificationFacade notificationFacade;

    private final UUID recipient = UUID.randomUUID();
    private final UUID actor = UUID.randomUUID();

    @Nested
    @DisplayName("알림 목록을 조회할 때")
    class GetNotifications {

        private void notificationsExist(List<Notification> notifications, boolean hasNext) {
            given(notificationService.getNotificationPage(eq(recipient), any()))
                    .willReturn(new SliceImpl<>(notifications, PageRequest.of(0, 20), hasNext));
        }

        @Test
        @DisplayName("알림이 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoNotification() {
            notificationsExist(List.of(), false);

            NotificationListResponse response = notificationFacade.getNotifications(recipient, PageQuery.of(0, 20));

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
            verifyNoInteractions(feedService, workoutService, exerciseService);
        }

        @Test
        @DisplayName("팔로우 알림에는 행위자 프로필이 붙고 피드 조회는 생략한다")
        void attachesActorProfileWithoutFeedForFollow() {
            Notification notification = NotificationFixture.withId(Notification.follow(new Follow(actor, recipient)));
            notificationsExist(List.of(notification), true);
            given(profileService.getProfilesByUserIds(List.of(actor)))
                    .willReturn(List.of(UserProfileFixture.profile(actor, "팔로워")));

            NotificationListResponse response = notificationFacade.getNotifications(recipient, PageQuery.of(0, 20));

            NotificationListResponse.NotificationResponse item =
                    response.items().getFirst();
            assertThat(item.id()).isEqualTo(notification.getId());
            assertThat(item.type()).isEqualTo(NotificationType.FOLLOW);
            assertThat(item.actor().userId()).isEqualTo(actor);
            assertThat(item.actor().nickname()).isEqualTo("팔로워");
            assertThat(item.feedId()).isNull();
            assertThat(item.workoutId()).isNull();
            assertThat(item.feedTitle()).isNull();
            assertThat(item.commentContent()).isNull();
            assertThat(response.hasNext()).isTrue();
            verifyNoInteractions(feedService, workoutService, exerciseService);
        }

        @Test
        @DisplayName("댓글 알림에는 운동 기록으로 만든 피드 제목과 댓글 내용이 붙는다")
        void attachesFeedTitleAndCommentForComment() {
            UUID exerciseId = UUID.randomUUID();
            MuscleCategory chest = MuscleCategoryFixture.chestEntity(UUID.randomUUID());
            MuscleCategory triceps = MuscleCategoryFixture.tricepsEntity(UUID.randomUUID());
            ExerciseMuscles exerciseMuscles =
                    new ExerciseMuscles(ExerciseFixture.benchPressMuscles(exerciseId, chest.getId(), triceps.getId()));
            CreateWorkoutRequest workoutRequest = WorkoutFixture.benchWorkoutRequest(UUID.randomUUID(), exerciseId);
            Workout workout = WorkoutFixture.toWorkout(recipient, workoutRequest);
            ReflectionTestUtils.setField(workout, "id", UUID.randomUUID());
            Feed feed = Feed.of(workout, workoutRequest.toShare());
            ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());
            FeedComment comment = new FeedComment(feed.getId(), actor, FeedFixture.COMMENT_CONTENT);
            ReflectionTestUtils.setField(comment, "id", UUID.randomUUID());
            Notification notification = NotificationFixture.withId(Notification.comment(feed, comment));

            notificationsExist(List.of(notification), false);
            given(feedService.getFeedsByIds(List.of(feed.getId()))).willReturn(List.of(feed));
            given(workoutService.getWorkoutsByIds(List.of(workout.getId()))).willReturn(List.of(workout));
            given(exerciseService.getExerciseMusclesByExerciseIds(Set.of(exerciseId)))
                    .willReturn(exerciseMuscles);
            given(exerciseService.getMusclesByExerciseIds(Set.of(exerciseId))).willReturn(List.of(chest, triceps));
            given(profileService.getProfilesByUserIds(List.of(actor)))
                    .willReturn(List.of(UserProfileFixture.profile(actor)));
            given(commentService.getCommentsByIds(List.of(comment.getId()))).willReturn(List.of(comment));

            NotificationListResponse response = notificationFacade.getNotifications(recipient, PageQuery.of(0, 20));

            NotificationListResponse.NotificationResponse item =
                    response.items().getFirst();
            assertThat(item.type()).isEqualTo(NotificationType.COMMENT);
            assertThat(item.feedId()).isEqualTo(feed.getId());
            assertThat(item.workoutId()).isEqualTo(workout.getId());
            assertThat(item.feedTitle()).isEqualTo(workout.title(exerciseMuscles, List.of(chest, triceps)));
            assertThat(item.commentId()).isEqualTo(comment.getId());
            assertThat(item.commentContent()).isEqualTo(FeedFixture.COMMENT_CONTENT);
        }
    }

    @Nested
    @DisplayName("안 읽은 수 조회와 읽음 처리를 할 때")
    class DelegateSimpleOperations {

        @Test
        @DisplayName("알림 서비스에 위임한다")
        void delegatesToNotificationService() {
            UUID notificationId = UUID.randomUUID();
            given(notificationService.getUnreadNotificationCount(recipient))
                    .willReturn(new UnreadNotificationCountResponse(4));

            assertThat(notificationFacade.getUnreadNotificationCount(recipient).count())
                    .isEqualTo(4);
            notificationFacade.readNotification(recipient, notificationId);
            notificationFacade.readAllNotifications(recipient);

            verify(notificationService).readNotification(recipient, notificationId);
            verify(notificationService).readAllNotifications(recipient);
        }
    }
}
