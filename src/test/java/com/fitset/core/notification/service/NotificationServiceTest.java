package com.fitset.core.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.notification.domain.Notification;
import com.fitset.core.notification.domain.NotificationType;
import com.fitset.core.notification.dto.NotificationListResponse;
import com.fitset.core.notification.dto.UnreadNotificationCountResponse;
import com.fitset.core.notification.event.NotificationCreatedEvent;
import com.fitset.core.notification.repository.NotificationRepository;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.Follow;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.dto.CreateWorkoutRequest;
import com.fitset.core.training.repository.WorkoutRepository;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.fixture.notification.NotificationFixture;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.training.WorkoutFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.common.PageQuery;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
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
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("알림 서비스")
class NotificationServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    NotificationRepository notificationRepository;

    @Mock
    UserProfileRepository userProfileRepository;

    @Mock
    FeedCommentRepository feedCommentRepository;

    @Mock
    FeedRepository feedRepository;

    @Mock
    WorkoutRepository workoutRepository;

    @Mock
    ExerciseMuscleRepository exerciseMuscleRepository;

    @Mock
    MuscleCategoryRepository muscleCategoryRepository;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @InjectMocks
    NotificationService notificationService;

    private final UUID recipient = UUID.randomUUID();
    private final UUID actor = UUID.randomUUID();

    private final UUID author = UUID.randomUUID();

    private Notification savedNotification() {
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        verify(eventPublisher).publishEvent(new NotificationCreatedEvent(captor.getValue()));

        return captor.getValue();
    }

    @Nested
    @DisplayName("알림 목록을 조회할 때")
    class GetNotifications {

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

            NotificationListResponse.NotificationResponse item =
                    response.items().getFirst();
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
            given(userProfileRepository.findAllByUserIdIn(List.of(actor)))
                    .willReturn(List.of(UserProfileFixture.profile(actor)));
            given(feedRepository.findAllByIdIn(List.of(feed.getId()))).willReturn(List.of(feed));
            given(workoutRepository.findAllByIdIn(List.of(workout.getId()))).willReturn(List.of(workout));
            given(exerciseMuscleRepository.findByExerciseIdIn(Set.of(exerciseId)))
                    .willReturn(exerciseMuscles.values());
            given(muscleCategoryRepository.findAllByExerciseIdIn(Set.of(exerciseId)))
                    .willReturn(List.of(chest, triceps));
            given(feedCommentRepository.findAllByIdIn(List.of(comment.getId()))).willReturn(List.of(comment));

            NotificationListResponse response = notificationService.getNotifications(recipient, PageQuery.of(0, 20));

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
    @DisplayName("안 읽은 알림 개수를 조회할 때")
    class GetUnreadNotificationCount {

        @Test
        @DisplayName("본인 앞으로 온 안 읽은 알림 수를 돌려준다")
        void returnsUnreadCountOfRecipient() {
            given(notificationRepository.countByRecipientIdAndReadAtIsNull(recipient))
                    .willReturn(3L);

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

    @Nested
    @DisplayName("댓글이 달렸을 때")
    class NotifyCommentCreated {

        private final Feed feed = FeedFixture.benchFeed(author);

        private FeedComment commentBy(UUID userId) {
            ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());
            FeedComment comment = new FeedComment(feed.getId(), userId, FeedFixture.COMMENT_CONTENT);
            ReflectionTestUtils.setField(comment, "id", UUID.randomUUID());

            return comment;
        }

        @Test
        @DisplayName("다른 사용자의 댓글이면 작성자 앞으로 댓글 알림을 저장한다")
        void savesCommentNotificationForAuthor() {
            FeedComment comment = commentBy(actor);

            notificationService.notifyCommentCreated(feed, comment);

            Notification saved = savedNotification();
            assertThat(saved.getRecipientId()).isEqualTo(author);
            assertThat(saved.getActorId()).isEqualTo(actor);
            assertThat(saved.getType()).isEqualTo(NotificationType.COMMENT);
            assertThat(saved.getFeedId()).isEqualTo(feed.getId());
            assertThat(saved.getCommentId()).isEqualTo(comment.getId());
        }

        @Test
        @DisplayName("자기 피드에 자기가 단 댓글이면 알림을 만들지 않는다")
        void skipsWhenSelfComment() {
            FeedComment comment = commentBy(author);

            notificationService.notifyCommentCreated(feed, comment);

            verify(notificationRepository, never()).save(any());
            verifyNoInteractions(eventPublisher);
        }
    }

    @Nested
    @DisplayName("댓글에 좋아요가 눌렸을 때")
    class NotifyCommentLiked {

        private final UUID feedId = UUID.randomUUID();
        private final FeedComment comment = new FeedComment(feedId, author, FeedFixture.COMMENT_CONTENT);

        @Test
        @DisplayName("다른 사용자가 누르면 댓글 작성자 앞으로 댓글 좋아요 알림을 저장한다")
        void savesCommentLikeNotificationForCommenter() {
            ReflectionTestUtils.setField(comment, "id", UUID.randomUUID());

            notificationService.notifyCommentLiked(comment, actor);

            Notification saved = savedNotification();
            assertThat(saved.getRecipientId()).isEqualTo(author);
            assertThat(saved.getActorId()).isEqualTo(actor);
            assertThat(saved.getType()).isEqualTo(NotificationType.COMMENT_LIKE);
            assertThat(saved.getFeedId()).isEqualTo(feedId);
            assertThat(saved.getCommentId()).isEqualTo(comment.getId());
        }

        @Test
        @DisplayName("자기 댓글에 자기가 누르면 알림을 만들지 않는다")
        void skipsWhenSelfCommentLike() {
            notificationService.notifyCommentLiked(comment, author);

            verify(notificationRepository, never()).save(any());
            verifyNoInteractions(eventPublisher);
        }
    }

    @Nested
    @DisplayName("피드에 좋아요가 눌렸을 때")
    class NotifyFeedLiked {

        private final Feed feed = FeedFixture.benchFeed(author);

        @Test
        @DisplayName("다른 사용자가 누르면 작성자 앞으로 피드 좋아요 알림을 저장한다")
        void savesFeedLikeNotificationForAuthor() {
            ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());

            notificationService.notifyFeedLiked(feed, actor);

            Notification saved = savedNotification();
            assertThat(saved.getRecipientId()).isEqualTo(author);
            assertThat(saved.getActorId()).isEqualTo(actor);
            assertThat(saved.getType()).isEqualTo(NotificationType.FEED_LIKE);
            assertThat(saved.getFeedId()).isEqualTo(feed.getId());
            assertThat(saved.getCommentId()).isNull();
        }

        @Test
        @DisplayName("자기 피드에 자기가 누르면 알림을 만들지 않는다")
        void skipsWhenSelfFeedLike() {
            notificationService.notifyFeedLiked(feed, author);

            verify(notificationRepository, never()).save(any());
            verifyNoInteractions(eventPublisher);
        }
    }

    @Nested
    @DisplayName("팔로우됐을 때")
    class NotifyFollowed {

        @Test
        @DisplayName("팔로우당한 사용자 앞으로 팔로워를 행위자로 한 팔로우 알림을 저장한다")
        void savesFollowNotificationForFollowee() {
            notificationService.notifyFollowed(new Follow(actor, author));

            Notification saved = savedNotification();
            assertThat(saved.getRecipientId()).isEqualTo(author);
            assertThat(saved.getActorId()).isEqualTo(actor);
            assertThat(saved.getType()).isEqualTo(NotificationType.FOLLOW);
            assertThat(saved.getFeedId()).isNull();
            assertThat(saved.getCommentId()).isNull();
        }
    }

    @Nested
    @DisplayName("다른 곳의 삭제 이벤트를 받을 때")
    class DeleteOnEvents {

        private final UUID id = UUID.randomUUID();

        @Test
        @DisplayName("피드가 지워지면 그 피드의 알림을 지운다")
        void deletesNotificationsOfFeed() {
            notificationService.deleteFeedNotifications(id);

            verify(notificationRepository).deleteAllByFeedId(id);
        }

        @Test
        @DisplayName("댓글이 지워지면 그 댓글의 알림을 지운다")
        void deletesNotificationsOfComment() {
            notificationService.deleteCommentNotifications(id);

            verify(notificationRepository).deleteAllByCommentId(id);
        }

        @Test
        @DisplayName("탈퇴하면 관련 알림을 모두 지운다")
        void deletesAllOnWithdrawal() {
            notificationService.deleteAllOf(id);

            verify(notificationRepository).deleteAllInvolvingUser(id);
        }
    }
}
