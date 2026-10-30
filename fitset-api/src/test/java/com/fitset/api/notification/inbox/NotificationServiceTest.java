package com.fitset.api.notification.inbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;

import com.fitset.api.fixture.social.FeedFixture;
import com.fitset.api.fixture.workout.WorkoutFixture;
import com.fitset.api.notification.inbox.dto.NotificationListResponse;
import com.fitset.api.notification.inbox.dto.UnreadNotificationCountResponse;
import com.fitset.api.workout.dto.CreateWorkoutRequest;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.ExerciseMuscles;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.fixture.notification.NotificationFixture;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.notification.Notification;
import com.fitset.core.domain.notification.NotificationRepository;
import com.fitset.core.domain.notification.NotificationType;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.social.follow.Follow;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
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
    class 사용자는_받은_알림_목록을_볼_수_있다 {

        @BeforeEach
        void 종목_근육_매핑은_기본으로_비어_있다() {
            lenient().when(exerciseMuscleRepository.findByExerciseIdIn(any())).thenReturn(new ExerciseMuscles(List.of()));
        }

        private void 알림이_있다(List<Notification> notifications, boolean hasNext) {
            given(notificationRepository.findAllByRecipientIdOrderByCreatedAtDescIdDesc(eq(recipient), any()))
                    .willReturn(new SliceImpl<>(notifications, PageRequest.of(0, 20), hasNext));
        }

        @Test
        void 알림이_없으면_빈_목록이다() {
            알림이_있다(List.of(), false);

            NotificationListResponse response = notificationService.getNotifications(recipient, 0, 20);

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        void 팔로우_알림에는_행위자_프로필이_붙고_피드_정보는_비어_있다() {
            Notification notification = NotificationFixture.withId(Notification.follow(new Follow(actor, recipient)));
            알림이_있다(List.of(notification), true);
            given(userProfileRepository.findAllByUserIdIn(List.of(actor)))
                    .willReturn(List.of(UserProfileFixture.profile(actor, "팔로워")));

            NotificationListResponse response = notificationService.getNotifications(recipient, 0, 20);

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
        void 댓글_알림에는_피드_제목과_댓글_내용이_붙는다() {
            CreateWorkoutRequest workoutRequest = WorkoutFixture.benchWorkoutRequest(UUID.randomUUID(), UUID.randomUUID());
            Workout workout = WorkoutFixture.toWorkout(recipient, workoutRequest);
            ReflectionTestUtils.setField(workout, "id", UUID.randomUUID());
            Feed feed = workoutRequest.toFeed(workout);
            ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());
            FeedComment comment = new FeedComment(feed.getId(), actor, FeedFixture.COMMENT_CONTENT);
            ReflectionTestUtils.setField(comment, "id", UUID.randomUUID());
            Notification notification = NotificationFixture.withId(Notification.comment(feed, comment));
            알림이_있다(List.of(notification), false);
            given(userProfileRepository.findAllByUserIdIn(List.of(actor)))
                    .willReturn(List.of(UserProfileFixture.profile(actor)));
            given(feedRepository.findAllByIdIn(List.of(feed.getId()))).willReturn(List.of(feed));
            given(workoutRepository.findAllByIdIn(List.of(workout.getId()))).willReturn(List.of(workout));
            given(feedCommentRepository.findAllByIdIn(List.of(comment.getId()))).willReturn(List.of(comment));

            NotificationListResponse response = notificationService.getNotifications(recipient, 0, 20);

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
    class 사용자는_안_읽은_알림_개수를_볼_수_있다 {

        @Test
        void 본인_앞으로_온_안_읽은_알림_수를_돌려준다() {
            given(notificationRepository.countByRecipientIdAndReadAtIsNull(recipient)).willReturn(3L);

            UnreadNotificationCountResponse response = notificationService.getUnreadNotificationCount(recipient);

            assertThat(response.count()).isEqualTo(3L);
        }
    }

    @Nested
    class 사용자는_받은_알림을_읽음_처리할_수_있다 {

        private final UUID stranger = UUID.randomUUID();
        private final Notification notification =
                NotificationFixture.withId(Notification.follow(new Follow(actor, recipient)));

        private void 알림이_있다() {
            given(notificationRepository.findById(notification.getId())).willReturn(Optional.of(notification));
        }

        @Test
        void 존재하지_않는_알림이면_NOTIFICATION_NOT_FOUND_예외() {
            UUID unknownId = UUID.randomUUID();
            given(notificationRepository.findById(unknownId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> notificationService.readNotification(recipient, unknownId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.NOTIFICATION_NOT_FOUND);
        }

        @Test
        void 수신자가_아니면_NOTIFICATION_FORBIDDEN_예외이고_읽음으로_바뀌지_않는다() {
            알림이_있다();

            assertThatThrownBy(() -> notificationService.readNotification(stranger, notification.getId()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.NOTIFICATION_FORBIDDEN);
            assertThat(notification.isRead()).isFalse();
        }

        @Test
        void 수신자가_요청하면_읽음으로_바뀐다() {
            알림이_있다();

            notificationService.readNotification(recipient, notification.getId());

            assertThat(notification.isRead()).isTrue();
        }

        @Test
        void 이미_읽은_알림은_처음_읽은_시각을_유지한다() {
            Instant firstReadAt = Instant.parse("2026-07-03T09:00:00Z");
            notification.read(firstReadAt);
            알림이_있다();

            notificationService.readNotification(recipient, notification.getId());

            assertThat(notification.getReadAt()).isEqualTo(firstReadAt);
        }
    }

    @Nested
    class 사용자는_알림을_한꺼번에_읽음_처리할_수_있다 {

        @Test
        void 본인_앞으로_온_알림을_모두_읽음으로_바꾼다() {
            notificationService.readAllNotifications(recipient);

            verify(notificationRepository).readAllByRecipientId(eq(recipient), any());
        }
    }
}
