package com.fitset.domain.training.workout.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.dto.WorkoutDetailResponse;
import com.fitset.domain.exercise.Exercise;
import com.fitset.domain.exercise.ExerciseRepository;
import com.fitset.domain.social.feed.domain.FeedVisibility;
import com.fitset.domain.training.workout.domain.Workout;
import com.fitset.domain.training.workout.domain.WorkoutExerciseSet;
import com.fitset.domain.training.workout.repository.WorkoutExerciseSetRepository;
import com.fitset.domain.training.workout.repository.WorkoutHeartRateRepository;
import com.fitset.domain.user.body.BodyWeightHistory;
import com.fitset.domain.user.body.BodyWeightHistoryRepository;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.training.workout.WorkoutFixture;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("운동 기록 상세 리더")
class WorkoutDetailReaderTest {

    @Mock WorkoutExerciseSetRepository workoutExerciseSetRepository;
    @Mock WorkoutHeartRateRepository workoutHeartRateRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) ExerciseRepository exerciseRepository;
    @Mock BodyWeightHistoryRepository bodyWeightHistoryRepository;
    @InjectMocks WorkoutDetailReader workoutDetailReader;

    private final UUID owner = UUID.randomUUID();
    private final UUID stranger = UUID.randomUUID();
    private final UUID workoutId = UUID.randomUUID();
    private final UUID exerciseId = UUID.randomUUID();
    private final Workout workout = WorkoutFixture.benchWorkout(owner, workoutId, null, exerciseId);
    private final Exercise bench = ExerciseFixture.benchPressEntity(exerciseId, UUID.randomUUID());

    private WorkoutDetailResponse read(
            UUID viewer,
            boolean weightHidden,
            boolean heartRateHidden,
            WorkoutDetailResponse.@Nullable FeedResponse feed
    ) {
        return workoutDetailReader.read(workout, weightHidden, heartRateHidden, feed, viewer);
    }

    private void exercisesExist() {
        given(exerciseRepository.findAllByIdIn(Set.of(exerciseId))).willReturn(List.of(bench));
    }

    private void heartRateExists() {
        given(workoutHeartRateRepository.findByWorkoutId(workoutId))
                .willReturn(Optional.of(WorkoutFixture.heartRate(workout)));
    }

    @Test
    @DisplayName("피드가 없으면 종목 이름이 붙은 기록을 피드 없이 돌려준다")
    void returnsWithExerciseNamesWithoutFeed() {
        exercisesExist();

        WorkoutDetailResponse response = read(owner, false, false, null);

        assertThat(response.id()).isEqualTo(workoutId);
        assertThat(response.feed()).isNull();
        assertThat(response.calories()).isNull();
        assertThat(response.exercises()).singleElement()
                .satisfies(exercise -> {
                    assertThat(exercise.exerciseName()).isEqualTo(ExerciseFixture.BENCH_PRESS_NAME);
                    assertThat(exercise.sets()).extracting(WorkoutDetailResponse.SetResponse::weight)
                            .containsExactly(new BigDecimal("60.00"), new BigDecimal("60.00"));
                });
    }

    @Test
    @DisplayName("피드 응답이 있으면 기록과 함께 돌려준다")
    void returnsWithFeed() {
        exercisesExist();
        WorkoutDetailResponse.FeedResponse feed = new WorkoutDetailResponse.FeedResponse(
                UUID.randomUUID(),
                new WorkoutDetailResponse.AuthorResponse(owner, "작성자", "https://example.com/profile.png"),
                "가슴 운동",
                null,
                FeedVisibility.PUBLIC,
                false,
                false,
                List.of(),
                List.of(),
                0,
                false,
                List.of(),
                WorkoutFixture.STARTED_AT);

        WorkoutDetailResponse response = read(stranger, false, false, feed);

        assertThat(response.feed()).isEqualTo(feed);
    }

    @Test
    @DisplayName("체중 기록이 있으면 칼로리를 계산한다")
    void calculatesCaloriesWhenBodyWeightExists() {
        exercisesExist();
        given(bodyWeightHistoryRepository.findFirstByUserIdAndMeasuredAtLessThanEqualOrderByMeasuredAtDesc(
                owner, WorkoutFixture.STARTED_AT))
                .willReturn(Optional.of(new BodyWeightHistory(owner, new BigDecimal("70"), WorkoutFixture.STARTED_AT)));

        // 3.5 MET x 70kg x 1시간 = 245kcal
        assertThat(read(owner, false, false, null).calories()).isEqualTo(245);
    }

    @Test
    @DisplayName("종목별 최고 기록인 세트에 personalRecord 가 표시된다")
    void marksPersonalRecordSet() {
        exercisesExist();
        WorkoutExerciseSet firstSet = workout.getExercises().getFirst().getSets().getFirst();
        given(workoutExerciseSetRepository
                .findFirstByUserIdAndExerciseIdAndRecordValueIsNotNullAndWorkoutExerciseWorkoutDeletedAtIsNullOrderByRecordValueDescCreatedAtAscIdAsc(
                        owner, bench.getId()))
                .willReturn(Optional.of(firstSet));

        WorkoutDetailResponse response = read(owner, false, false, null);

        assertThat(response.exercises().getFirst().sets())
                .extracting(WorkoutDetailResponse.SetResponse::personalRecord)
                .containsExactly(true, false);
    }

    @Test
    @DisplayName("소유자는 최대 심박까지 본다")
    void ownerSeesMaxHeartRate() {
        exercisesExist();
        heartRateExists();

        assertThat(read(owner, false, false, null).heartRate().maxBpm()).isEqualTo(WorkoutFixture.MAX_BPM);
    }

    @Test
    @DisplayName("무게를 숨기면 무게와 1RM 을 가린다")
    void hidesWeightAndOneRepMax() {
        exercisesExist();

        WorkoutDetailResponse response = read(stranger, true, false, null);

        assertThat(response.exercises().getFirst().sets())
                .allSatisfy(set -> {
                    assertThat(set.weight()).isNull();
                    assertThat(set.oneRepMax()).isNull();
                });
    }

    @Test
    @DisplayName("심박을 숨기면 심박을 주지 않고 조회하지도 않는다")
    void omitsHeartRateWithoutQuerying() {
        exercisesExist();

        WorkoutDetailResponse response = read(stranger, false, true, null);

        assertThat(response.heartRate()).isNull();
        verify(workoutHeartRateRepository, never()).findByWorkoutId(any());
    }

    @Test
    @DisplayName("심박을 숨기지 않아도 남에게는 최대 심박을 가린다")
    void hidesMaxHeartRateFromStranger() {
        exercisesExist();
        heartRateExists();

        WorkoutDetailResponse response = read(stranger, false, false, null);

        assertThat(response.heartRate().averageBpm()).isEqualTo(WorkoutFixture.AVERAGE_BPM);
        assertThat(response.heartRate().maxBpm()).isNull();
    }
}
