package com.fitset.domain.social.feed.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;

import com.fitset.domain.exercise.ExerciseMuscleRepository;
import com.fitset.domain.exercise.ExerciseMuscles;
import com.fitset.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.domain.FeedSummary;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.training.workout.domain.Workout;
import com.fitset.domain.training.workout.repository.WorkoutRepository;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetErrorResponseException;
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

@ExtendWith(MockitoExtension.class)
@DisplayName("피드 요약 읽기")
class FeedSummaryReaderTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) FeedRepository feedRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) WorkoutRepository workoutRepository;
    @Mock ExerciseMuscleRepository exerciseMuscleRepository;
    @Mock MuscleCategoryRepository muscleCategoryRepository;
    @InjectMocks FeedSummaryReader feedSummaryReader;

    private final UUID author = UUID.randomUUID();
    private final Workout workout = FeedFixture.benchWorkout(author);
    private final Feed feed = FeedFixture.benchFeed(workout);

    @BeforeEach
    void emptyExerciseMusclesByDefault() {
        lenient().when(exerciseMuscleRepository.findByExerciseIdIn(any())).thenReturn(new ExerciseMuscles(List.of()));
    }

    private void feedAndWorkoutFound() {
        given(feedRepository.findAllByIdIn(List.of(feed.getId()))).willReturn(List.of(feed));
        given(workoutRepository.findAllByIdIn(List.of(workout.getId()))).willReturn(List.of(workout));
    }

    @Nested
    @DisplayName("여러 피드를 읽을 때")
    class Read {

        @Test
        @DisplayName("피드의 기록 제목과 작성자·내용을 담아 준다")
        void summarizesFeedWithWorkoutTitle() {
            feedAndWorkoutFound();

            List<FeedSummary> summaries = feedSummaryReader.read(List.of(feed.getId()));

            assertThat(summaries).singleElement().satisfies(summary -> {
                assertThat(summary.feedId()).isEqualTo(feed.getId());
                assertThat(summary.userId()).isEqualTo(author);
                assertThat(summary.workoutId()).isEqualTo(workout.getId());
                assertThat(summary.title()).isEqualTo("금요일 저녁 운동");
                assertThat(summary.content()).isEqualTo(feed.getContent());
            });
        }
    }

    @Nested
    @DisplayName("피드 하나를 찾을 때")
    class Find {

        @Test
        @DisplayName("피드가 없으면 비어 있다")
        void emptyWhenMissing() {
            UUID unknownId = UUID.randomUUID();
            given(feedRepository.findAllByIdIn(List.of(unknownId))).willReturn(List.of());

            assertThat(feedSummaryReader.find(unknownId)).isEmpty();
        }
    }

    @Nested
    @DisplayName("반드시 있어야 하는 피드를 읽을 때")
    class Get {

        @Test
        @DisplayName("피드가 없으면 FEED_NOT_FOUND 예외가 발생한다")
        void feedNotFoundWhenMissing() {
            UUID unknownId = UUID.randomUUID();
            given(feedRepository.findById(unknownId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> feedSummaryReader.get(unknownId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
        }

        @Test
        @DisplayName("기록이 없으면 WORKOUT_NOT_FOUND 예외가 발생한다")
        void workoutNotFoundWhenMissing() {
            given(feedRepository.findById(feed.getId())).willReturn(Optional.of(feed));
            given(workoutRepository.findByIdAndDeletedAtIsNull(workout.getId())).willReturn(Optional.empty());

            assertThatThrownBy(() -> feedSummaryReader.get(feed.getId()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_NOT_FOUND);
        }
    }
}
