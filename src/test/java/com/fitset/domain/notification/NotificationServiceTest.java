package com.fitset.domain.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;

import com.fitset.api.dto.CreateWorkoutRequest;
import com.fitset.api.dto.NotificationListResponse;
import com.fitset.api.dto.UnreadNotificationCountResponse;
import com.fitset.domain.exercise.ExerciseMuscleRepository;
import com.fitset.domain.exercise.ExerciseMuscles;
import com.fitset.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.domain.social.comment.FeedComment;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.social.follow.Follow;
import com.fitset.domain.training.workout.domain.Workout;
import com.fitset.domain.training.workout.repository.WorkoutRepository;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.fixture.notification.NotificationFixture;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.training.workout.WorkoutFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.common.PageQuery;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetErrorResponseException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("알림 서비스")
class NotificationServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) NotificationRepository notificationRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock FeedRepository feedRepository;
    @Mock FeedCommentRepository feedCommentRepository;
    @Mock WorkoutRepository workoutRepository;
    @Mock ExerciseMuscleRepository exerciseMuscleRepository;
    @Mock MuscleCategoryRepository muscleCategoryRepository;
    @InjectMocks NotificationService notificationService;

    private final UUID recipient = UUID.randomUUID();
    private final UUID actor = UUID.randomUUID();

    @Nested
    @DisplayName("알림 목록을 조회할 때")
    class GetNotifications {

        @BeforeEach
        void emptyExerciseMusclesByDefault() {
            lenient().when(exerciseMuscleRepository.findByExerciseIdIn(any())).thenReturn(new ExerciseMuscles(List.of()));
        }

        private void notificationsExist(List<Notification> notifications, boolean hasNext) {
            given(notificationRepository.findAllByRecipientIdOrderByCreatedAtDescIdDesc(eq(recipient), any()))
                    .willReturn(new SliceImpl<>(notifications, PageRequest.of(0, 20), hasNext));
        }

        @Test
        @DisplayName("알림이 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoNotification() {
            notificationsExist(List.of(), false);

            NotificationListResponse response = notificationService.getNotifications(recipient, PageQuery.of(0, 20));

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        @DisplayName("팔로우 알림에는 행위자 프로필이 붙고 피드 정보는 비어 있다")
        void attachesActorProfileWithoutFeedForFollow() {
            Notification notification = NotificationFixture.withId(Notification.follow(new Follow(actor, recipient)));
            notificationsExist(List.of(notification), true);
            given(userProfileRepository.findAllByUserIdIn(List.of(actor)))
                    .willReturn(List.of(UserProfileFixture.profile(actor, "팔로워")));

            NotificationListResponse response = notificationService.getNotifications(recipient, PageQuery.of(0, 20));

            NotificationListResponse.NotificationResponse item = response.items().getFirst();
            assertThat(item.id()).isEqualTo(notification.getId());
            assertThat(item.type()).isEqualTo(NotificationType.FOLLOW);
            assertThat(item.actor().userId()).isEqualTo(actor);
            assertThat(item.actor().nickname()).isEqualTo("팔로워");
            assertThat(item.actor().profileImageUrl()).isEqualTo(UserProfileFixture.PROFILE_IMAGE_URL);
            assertThat(item.feedId()).isNull();
            assertThat(item.workoutId()).isNull();
            assertThat(item.feedTitle()).isNull();
            assertThat(item.commentContent()).isNull();
            assertThat(item.read()).isFalse();
            assertThat(response.hasNext()).isTrue();
        }

        @Test
        @DisplayName("댓글 알림에는 피드 제목과 댓글 내용이 붙는다")
        void attachesFeedTitleAndCommentForComment() {
            CreateWorkoutRequest workoutRequest = WorkoutFixture.benchWorkoutRequest(UUID.randomUUID(), UUID.randomUUID());
            Workout workout = WorkoutFixture.toWorkout(recipient, workoutRequest);
            ReflectionTestUtils.setField(workout, "id", UUID.randomUUID());
            Feed feed = Feed.of(workout, workoutRequest.toShare());
            ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());
            FeedComment comment = new FeedComment(feed.getId(), actor, FeedFixture.COMMENT_CONTENT);
            ReflectionTestUtils.setField(comment, "id", UUID.randomUUID());
            Notification notification = NotificationFixture.withId(Notification.comment(feed, comment));
            notificationsExist(List.of(notification), false);
            given(userProfileRepository.findAllByUserIdIn(List.of(actor)))
                    .willReturn(List.of(UserProfileFixture.profile(actor)));
            given(feedRepository.findAllByIdIn(List.of(feed.getId()))).willReturn(List.of(feed));
            given(workoutRepository.findAllByIdIn(List.of(workout.getId()))).willReturn(List.of(workout));
            given(feedCommentRepository.findAllByIdIn(List.of(comment.getId()))).willReturn(List.of(comment));

            NotificationListResponse response = notificationService.getNotifications(recipient, PageQuery.of(0, 20));

            NotificationListResponse.NotificationResponse item = response.items().getFirst();
            assertThat(item.type()).isEqualTo(NotificationType.COMMENT);
            assertThat(item.feedId()).isEqualTo(feed.getId());
            assertThat(item.workoutId()).isEqualTo(workout.getId());
            assertThat(item.feedTitle()).isEqualTo("금요일 저녁 운동");
            assertThat(item.commentId()).isEqualTo(comment.getId());
            assertThat(item.commentContent()).isEqualTo(FeedFixture.COMMENT_CONTENT);
        }
    }

    @Nested
    @DisplayName("안 읽은 알림 개수를 조회할 때")
    class GetUnreadNotificationCount {

        @Test
        @DisplayName("본인 앞으로 온 안 읽은 알림 수를 돌려준다")
        void returnsUnreadCountOfRecipient() {
            given(notificationRepository.countByRecipientIdAndReadAtIsNull(recipient)).willReturn(3L);

            UnreadNotificationCountResponse response = notificationService.getUnreadNotificationCount(recipient);

            assertThat(response.count()).isEqualTo(3L);
        }
    }

    @Nested
    @DisplayName("알림을 읽음 처리할 때")
    class ReadNotification {

        private final UUID stranger = UUID.randomUUID();
        private final Notification notification =
                NotificationFixture.withId(Notification.follow(new Follow(actor, recipient)));

        private void notificationExists() {
            given(notificationRepository.findById(notification.getId())).willReturn(Optional.of(notification));
        }

        @Test
        @DisplayName("존재하지 않는 알림이면 NOTIFICATION_NOT_FOUND 예외가 발생한다")
        void notFoundWhenMissing() {
            UUID unknownId = UUID.randomUUID();
            given(notificationRepository.findById(unknownId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> notificationService.readNotification(recipient, unknownId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.NOTIFICATION_NOT_FOUND);
        }

        @Test
        @DisplayName("수신자가 아니면 NOTIFICATION_FORBIDDEN 예외가 발생하고 읽음으로 바뀌지 않는다")
        void forbiddenAndUnchangedWhenNotRecipient() {
            notificationExists();

            assertThatThrownBy(() -> notificationService.readNotification(stranger, notification.getId()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.NOTIFICATION_FORBIDDEN);
            assertThat(notification.isRead()).isFalse();
        }

        @Test
        @DisplayName("수신자가 요청하면 읽음으로 바뀐다")
        void marksReadWhenRecipient() {
            notificationExists();

            notificationService.readNotification(recipient, notification.getId());

            assertThat(notification.isRead()).isTrue();
        }

        @Test
        @DisplayName("이미 읽은 알림은 처음 읽은 시각을 유지한다")
        void keepsFirstReadAt() {
            Instant firstReadAt = Instant.parse("2026-07-03T09:00:00Z");
            notification.read(firstReadAt);
            notificationExists();

            notificationService.readNotification(recipient, notification.getId());

            assertThat(notification.getReadAt()).isEqualTo(firstReadAt);
        }
    }

    @Nested
    @DisplayName("알림을 모두 읽음 처리할 때")
    class ReadAllNotifications {

        @Test
        @DisplayName("본인 앞으로 온 알림을 모두 읽음으로 바꾼다")
        void marksAllReadForRecipient() {
            notificationService.readAllNotifications(recipient);

            verify(notificationRepository).readAllByRecipientId(eq(recipient), any());
        }
    }
}
