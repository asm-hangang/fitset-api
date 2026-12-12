package com.fitset.core.training.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.support.RepositoryTestSupport;
import com.fitset.core.training.domain.ExerciseLoad;
import com.fitset.core.training.domain.RecoveryWindow;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutExercise;
import com.fitset.core.training.domain.WorkoutPeriod;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.training.WorkoutFixture;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@DisplayName("운동 세트 리포지토리")
class WorkoutExerciseSetRepositoryTest extends RepositoryTestSupport {

    private static final Instant NOW = Instant.parse("2026-09-20T09:00:00Z");
    private static final RecoveryWindow LAST_EIGHT_DAYS =
            new RecoveryWindow(Instant.parse("2026-09-12T09:00:00Z"), NOW);

    @Autowired
    WorkoutExerciseSetRepository workoutExerciseSetRepository;

    private UUID ownerId;
    private Exercise bench;

    @BeforeEach
    void setUp() {
        ownerId = UUID.randomUUID();
        bench = saveBenchPress();
    }

    private void finishWorkout(UUID userId, String endedAt) {
        Instant end = Instant.parse(endedAt);
        workoutRepository.save(
                WorkoutFixture.benchWorkoutEntity(userId, null, bench.getId(), end.minusSeconds(3900), end));
    }

    private List<ExerciseLoad> exerciseLoads() {
        return workoutExerciseSetRepository.findExerciseLoadsByUserIdAndEndedAtBetween(
                ownerId, LAST_EIGHT_DAYS.from(), LAST_EIGHT_DAYS.to());
    }

    @Nested
    @DisplayName("구간 안 세트를 운동별로 접을 때")
    class FindExerciseLoads {

        @Test
        @DisplayName("종목의 세트 수를 운동 종료 시각과 함께 돌려준다")
        void returnsSetCountWithEndedAt() {
            finishWorkout(ownerId, "2026-09-19T10:00:00Z");

            List<ExerciseLoad> loads = exerciseLoads();

            assertThat(loads).singleElement().satisfies(load -> {
                assertThat(load.exerciseId()).isEqualTo(bench.getId());
                assertThat(load.endedAt()).isEqualTo(Instant.parse("2026-09-19T10:00:00Z"));
                assertThat(load.setCount()).isEqualTo(2);
            });
        }

        @Test
        @DisplayName("운동이 여럿이면 시각마다 따로 온다")
        void returnsPerWorkoutWhenMultiple() {
            finishWorkout(ownerId, "2026-09-19T10:00:00Z");
            finishWorkout(ownerId, "2026-09-17T10:00:00Z");

            List<ExerciseLoad> loads = exerciseLoads();

            assertThat(loads)
                    .hasSize(2)
                    .extracting(ExerciseLoad::endedAt)
                    .containsExactlyInAnyOrder(
                            Instant.parse("2026-09-19T10:00:00Z"), Instant.parse("2026-09-17T10:00:00Z"));
        }

        @Test
        @DisplayName("기록이 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoWorkout() {
            assertThat(exerciseLoads()).isEmpty();
        }
    }

    @Nested
    @DisplayName("구간 밖 기록을 거를 때")
    class ExcludeOutsideWindow {

        @Test
        @DisplayName("구간보다 먼저 끝난 운동은 빠진다")
        void excludesWorkoutsEndedBeforeWindow() {
            finishWorkout(ownerId, "2026-09-11T10:00:00Z");

            assertThat(exerciseLoads()).isEmpty();
        }

        @Test
        @DisplayName("남의 기록은 섞이지 않는다")
        void excludesOthersWorkouts() {
            finishWorkout(UUID.randomUUID(), "2026-09-19T10:00:00Z");

            assertThat(exerciseLoads()).isEmpty();
        }
    }

    @Nested
    @DisplayName("종목 최고 기록을 조회할 때")
    class FindPersonalRecordIds {

        @Autowired
        WorkoutRepository workoutRepository;

        private Workout oneSetWorkout(UUID userId, Exercise exercise, String weight, int reps) {
            Workout workout = new Workout(
                    userId,
                    UUID.randomUUID(),
                    null,
                    new WorkoutPeriod(
                            Instant.parse("2026-09-19T09:00:00Z"),
                            Instant.parse("2026-09-19T10:05:00Z"),
                            3600,
                            Instant.parse("2026-12-01T09:00:00Z")),
                    List.of(new WorkoutExercise.Spec(
                            exercise.getId(),
                            exercise.getExerciseType(),
                            List.of(new WorkoutExercise.SetSpec(new BigDecimal(weight), reps, null, 60)))));
            return workoutRepository.save(workout);
        }

        private UUID setIdOf(Workout workout) {
            return workout.getExercises().getFirst().getSets().getFirst().getId();
        }

        private List<UUID> personalRecordIds(Exercise... exercises) {
            em.flush();
            em.clear();
            return workoutExerciseSetRepository.findPersonalRecordSetIds(
                    ownerId, Stream.of(exercises).map(Exercise::getId).toList());
        }

        @Test
        @DisplayName("지운 기록과 남의 기록이 더 커도 내 기록에서 고른다")
        void picksMineEvenIfDeletedOrOthersBigger() {
            UUID mine = setIdOf(oneSetWorkout(ownerId, bench, "60.00", 10));
            workoutRepository
                    .findByIdAndDeletedAtIsNull(
                            oneSetWorkout(ownerId, bench, "100.00", 10).getId())
                    .orElseThrow()
                    .deleteBy(ownerId, Instant.now());
            oneSetWorkout(UUID.randomUUID(), bench, "120.00", 10);

            assertThat(personalRecordIds(bench)).containsExactly(mine);
        }

        @Test
        @DisplayName("비교값이 같으면 먼저 세운 기록을 고른다")
        void picksEarlierWhenTied() {
            UUID first = setIdOf(oneSetWorkout(ownerId, bench, "60.00", 10));
            oneSetWorkout(ownerId, bench, "60.00", 10);

            assertThat(personalRecordIds(bench)).containsExactly(first);
        }

        @Test
        @DisplayName("종목마다 하나씩 고른다")
        void picksOnePerExercise() {
            Exercise squat = exerciseRepository.save(ExerciseFixture.squatEntity(bench.getEquipmentId()));
            oneSetWorkout(ownerId, bench, "60.00", 10);
            UUID benchRecord = setIdOf(oneSetWorkout(ownerId, bench, "80.00", 10));
            UUID squatRecord = setIdOf(oneSetWorkout(ownerId, squat, "100.00", 5));

            assertThat(personalRecordIds(bench, squat)).containsExactlyInAnyOrder(benchRecord, squatRecord);
        }

        @Test
        @DisplayName("기록이 없는 종목은 빠진다")
        void skipsExerciseWithoutRecord() {
            assertThat(personalRecordIds(bench)).isEmpty();
        }
    }
}
