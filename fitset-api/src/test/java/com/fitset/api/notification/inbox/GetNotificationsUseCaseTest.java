package com.fitset.api.notification.inbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;

import com.fitset.api.fixture.social.FeedFixture;
import com.fitset.api.fixture.workout.WorkoutFixture;
import com.fitset.api.workout.CreateWorkoutUseCase;
import com.fitset.api.workout.mapper.CreateWorkoutMapper;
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
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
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
class GetNotificationsUseCaseTest {

    @Mock NotificationRepository notificationRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock FeedRepository feedRepository;
    @Mock FeedCommentRepository feedCommentRepository;
    @Mock WorkoutRepository workoutRepository;
    @Mock ExerciseMuscleRepository exerciseMuscleRepository;
    @Mock MuscleCategoryRepository muscleCategoryRepository;
    @InjectMocks GetNotificationsUseCase getNotificationsUseCase;

    private final UUID recipient = UUID.randomUUID();
    private final UUID actor = UUID.randomUUID();

    @BeforeEach
    void 종목_근육_매핑은_기본으로_비어_있다() {
        lenient().when(exerciseMuscleRepository.findByExerciseIdIn(any())).thenReturn(new ExerciseMuscles(List.of()));
    }

    private void 알림이_있다(List<Notification> notifications, boolean hasNext) {
        given(notificationRepository.findAllByRecipientIdOrderByCreatedAtDescIdDesc(eq(recipient), any()))
                .willReturn(new SliceImpl<>(notifications, PageRequest.of(0, 20), hasNext));
    }

    private GetNotificationsUseCase.Output 조회() {
        return getNotificationsUseCase.execute(new GetNotificationsUseCase.Input(recipient, 0, 20));
    }

    @Nested
    class 사용자는_받은_알림_목록을_볼_수_있다 {

        @Test
        void 알림이_없으면_빈_목록이다() {
            알림이_있다(List.of(), false);

            GetNotificationsUseCase.Output output = 조회();

            assertThat(output.items()).isEmpty();
            assertThat(output.hasNext()).isFalse();
        }

        @Test
        void 팔로우_알림에는_행위자_프로필이_붙고_피드_정보는_비어_있다() {
            Notification notification = NotificationFixture.withId(Notification.follow(new Follow(actor, recipient)));
            알림이_있다(List.of(notification), true);
            given(userProfileRepository.findAllByUserIdIn(List.of(actor)))
                    .willReturn(List.of(UserProfileFixture.profile(actor, "팔로워")));

            GetNotificationsUseCase.Output output = 조회();

            GetNotificationsUseCase.Output.Notification item = output.items().getFirst();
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
            assertThat(output.hasNext()).isTrue();
        }

        @Test
        void 댓글_알림에는_피드_제목과_댓글_내용이_붙는다() {
            CreateWorkoutUseCase.Input workoutInput = WorkoutFixture
                    .benchWorkoutRequest(UUID.randomUUID(), UUID.randomUUID()).toInput(recipient);
            Workout workout = WorkoutFixture.toWorkout(workoutInput);
            ReflectionTestUtils.setField(workout, "id", UUID.randomUUID());
            Feed feed = CreateWorkoutMapper.toFeed(workoutInput, workout);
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

            GetNotificationsUseCase.Output output = 조회();

            GetNotificationsUseCase.Output.Notification item = output.items().getFirst();
            assertThat(item.type()).isEqualTo(NotificationType.COMMENT);
            assertThat(item.feedId()).isEqualTo(feed.getId());
            assertThat(item.workoutId()).isEqualTo(workout.getId());
            assertThat(item.feedTitle()).isEqualTo("금요일 저녁 운동");
            assertThat(item.commentId()).isEqualTo(comment.getId());
            assertThat(item.commentContent()).isEqualTo(FeedFixture.COMMENT_CONTENT);
        }
    }
}
