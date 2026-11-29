package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.core.exercise.domain.ExerciseMuscle;
import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleRole;
import com.fitset.core.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedSummary;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.repository.WorkoutRepository;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.fixture.social.FeedFixture;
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

@ExtendWith(MockitoExtension.class)
@DisplayName("피드 요약 리더")
class FeedSummaryReaderTest {

    @Mock
    WorkoutRepository workoutRepository;

    @Mock
    ExerciseMuscleRepository exerciseMuscleRepository;

    @Mock
    MuscleCategoryRepository muscleCategoryRepository;

    @InjectMocks
    FeedSummaryReader feedSummaryReader;

    private final UUID author = UUID.randomUUID();

    @Nested
    @DisplayName("피드 하나의 요약을 읽을 때")
    class Read {

        @Test
        @DisplayName("기록의 주동근으로 만든 제목과 피드의 작성자·기록·내용을 담는다")
        void summarizesFeedWithWorkoutTitle() {
            // given
            Workout workout = FeedFixture.benchWorkout(author);
            Feed feed = FeedFixture.benchFeed(workout);
            UUID exerciseId = workout.exerciseIds().iterator().next();
            UUID chestId = UUID.randomUUID();
            given(workoutRepository.findAllByIdIn(List.of(workout.getId()))).willReturn(List.of(workout));
            given(exerciseMuscleRepository.findByExerciseIdIn(Set.of(exerciseId)))
                    .willReturn(
                            new ExerciseMuscles(List.of(new ExerciseMuscle(exerciseId, chestId, MuscleRole.PRIMARY))));
            given(muscleCategoryRepository.findAllByExerciseIdIn(Set.of(exerciseId)))
                    .willReturn(List.of(MuscleCategoryFixture.chestEntity(chestId)));

            // when
            FeedSummary summary = feedSummaryReader.read(feed);

            // then
            assertThat(summary.feedId()).isEqualTo(feed.getId());
            assertThat(summary.userId()).isEqualTo(author);
            assertThat(summary.workoutId()).isEqualTo(workout.getId());
            assertThat(summary.title()).isEqualTo(FeedFixture.BENCH_FEED_TITLE);
            assertThat(summary.content()).isEqualTo(feed.getContent());
        }
    }

    @Nested
    @DisplayName("피드 여럿의 요약을 읽을 때")
    class ReadAll {

        @Test
        @DisplayName("기록과 근육을 한 번씩만 조회해 피드 순서대로 요약한다")
        void summarizesFeedsInOrder() {
            // given
            Workout firstWorkout = FeedFixture.benchWorkout(author);
            Workout secondWorkout = FeedFixture.benchWorkout(author);
            Feed first = FeedFixture.benchFeed(firstWorkout);
            Feed second = FeedFixture.benchFeed(secondWorkout);
            given(workoutRepository.findAllByIdIn(List.of(firstWorkout.getId(), secondWorkout.getId())))
                    .willReturn(List.of(secondWorkout, firstWorkout));
            given(exerciseMuscleRepository.findByExerciseIdIn(any())).willReturn(new ExerciseMuscles(List.of()));

            // when
            List<FeedSummary> summaries = feedSummaryReader.readAll(List.of(first, second));

            // then
            assertThat(summaries).extracting(FeedSummary::feedId).containsExactly(first.getId(), second.getId());
            assertThat(summaries)
                    .extracting(FeedSummary::workoutId)
                    .containsExactly(firstWorkout.getId(), secondWorkout.getId());
        }

        @Test
        @DisplayName("피드가 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoFeed() {
            given(exerciseMuscleRepository.findByExerciseIdIn(any())).willReturn(new ExerciseMuscles(List.of()));

            assertThat(feedSummaryReader.readAll(List.of())).isEmpty();
        }
    }
}
