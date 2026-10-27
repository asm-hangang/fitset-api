package com.fitset.api.workout.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.fixture.social.FeedFixture;
import com.fitset.api.fixture.workout.WorkoutFixture;
import com.fitset.api.workout.service.WorkoutService;
import com.fitset.core.domain.social.Feed;
import com.fitset.core.domain.social.repository.FeedRepository;
import com.fitset.core.domain.social.service.FeedService;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.repository.WorkoutHeartRateRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DeleteWorkoutUseCaseTest {

    @Mock WorkoutService workoutService;
    @Mock WorkoutHeartRateRepository workoutHeartRateRepository;
    @Mock FeedRepository feedRepository;
    @Mock FeedService feedService;
    @InjectMocks DeleteWorkoutUseCase deleteWorkoutUseCase;

    private final UUID owner = UUID.randomUUID();
    private final UUID workoutId = UUID.randomUUID();
    private final Workout workout = WorkoutFixture.benchWorkout(owner, workoutId, null, UUID.randomUUID());
    private final DeleteWorkoutUseCase.Input input = new DeleteWorkoutUseCase.Input(owner, workoutId);

    @BeforeEach
    void setUp() {
        given(workoutService.getWorkout(owner, workoutId)).willReturn(workout);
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
        void 피드가_있으면_피드도_함께_지운다() {
            Feed feed = FeedFixture.benchFeed(workout);
            given(feedRepository.findByWorkoutId(workoutId)).willReturn(Optional.of(feed));

            deleteWorkoutUseCase.execute(input);

            verify(feedService).deleteFeed(feed);
        }

        @Test
        void 피드가_없으면_피드_삭제를_하지_않는다() {
            given(feedRepository.findByWorkoutId(workoutId)).willReturn(Optional.empty());

            deleteWorkoutUseCase.execute(input);

            verify(feedService, never()).deleteFeed(any());
        }
    }
}
