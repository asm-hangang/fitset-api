package com.fitset.api.workout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.fixture.social.FeedFixture;
import com.fitset.api.fixture.workout.WorkoutFixture;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.notification.NotificationRepository;
import com.fitset.core.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedLikeRepository;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutHeartRateRepository;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DeleteWorkoutUseCaseTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) WorkoutRepository workoutRepository;
    @Mock WorkoutHeartRateRepository workoutHeartRateRepository;
    @Mock NotificationRepository notificationRepository;
    @Mock FeedCommentLikeRepository feedCommentLikeRepository;
    @Mock FeedCommentRepository feedCommentRepository;
    @Mock FeedLikeRepository feedLikeRepository;
    @Mock FeedRepository feedRepository;
    @InjectMocks DeleteWorkoutUseCase deleteWorkoutUseCase;

    private final UUID owner = UUID.randomUUID();
    private final UUID workoutId = UUID.randomUUID();
    private final Workout workout = WorkoutFixture.benchWorkout(owner, workoutId, null, UUID.randomUUID());
    private final DeleteWorkoutUseCase.Input input = new DeleteWorkoutUseCase.Input(owner, workoutId);

    @BeforeEach
    void setUp() {
        given(workoutRepository.findByIdAndDeletedAtIsNull(workoutId)).willReturn(Optional.of(workout));
    }

    @Nested
    class 사용자는_운동_기록을_삭제할_수_있다 {

        @Test
        void 삭제하면_deletedAt_이_찍히고_심박_요약을_지운다() {
            given(feedRepository.findByWorkoutId(workoutId)).willReturn(Optional.empty());

            deleteWorkoutUseCase.execute(input);

            assertThat(workout.getDeletedAt()).isNotNull();
            verify(workoutHeartRateRepository).deleteByWorkoutId(workoutId);
        }

        @Test
        void 피드가_있으면_알림_댓글_좋아요_댓글_피드_좋아요를_지운_다음에_피드를_지운다() {
            Feed feed = FeedFixture.benchFeed(workout);
            given(feedRepository.findByWorkoutId(workoutId)).willReturn(Optional.of(feed));

            deleteWorkoutUseCase.execute(input);

            InOrder order = inOrder(
                    notificationRepository, feedCommentLikeRepository, feedCommentRepository, feedLikeRepository, feedRepository);
            order.verify(notificationRepository).deleteAllByFeedId(feed.getId());
            order.verify(feedCommentLikeRepository).deleteAllByFeedId(feed.getId());
            order.verify(feedCommentRepository).deleteAllByFeedId(feed.getId());
            order.verify(feedLikeRepository).deleteAllByFeedId(feed.getId());
            order.verify(feedRepository).delete(feed);
        }

        @Test
        void 피드가_없으면_피드_삭제를_하지_않는다() {
            given(feedRepository.findByWorkoutId(workoutId)).willReturn(Optional.empty());

            deleteWorkoutUseCase.execute(input);

            verify(feedRepository, never()).delete(any());
        }

        @Test
        void 존재하지_않는_기록이면_WORKOUT_NOT_FOUND_예외() {
            given(workoutRepository.findByIdAndDeletedAtIsNull(workoutId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> deleteWorkoutUseCase.execute(input))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_NOT_FOUND);
        }

        @Test
        void 소유자가_아니면_WORKOUT_FORBIDDEN_예외이고_지우지_않는다() {
            assertThatThrownBy(() -> deleteWorkoutUseCase.execute(new DeleteWorkoutUseCase.Input(UUID.randomUUID(), workoutId)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_FORBIDDEN);
            assertThat(workout.getDeletedAt()).isNull();
            verify(workoutHeartRateRepository, never()).deleteByWorkoutId(workoutId);
        }
    }
}
