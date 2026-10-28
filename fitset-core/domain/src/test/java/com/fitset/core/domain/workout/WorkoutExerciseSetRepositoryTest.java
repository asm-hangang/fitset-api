package com.fitset.core.domain.workout;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.fixture.exercise.ExercisePersister;
import com.fitset.core.domain.fixture.workout.WorkoutPersister;
import com.fitset.core.domain.recovery.ExerciseLoad;
import com.fitset.core.domain.recovery.RecoveryWindow;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class WorkoutExerciseSetRepositoryTest extends RepositoryTestSupport {

    private static final Instant NOW = Instant.parse("2026-09-20T09:00:00Z");
    private static final RecoveryWindow 최근_여드레 =
            new RecoveryWindow(Instant.parse("2026-09-12T09:00:00Z"), NOW);

    @Autowired
    WorkoutExerciseSetRepository workoutExerciseSetRepository;

    private UUID ownerId;
    private Exercise bench;

    @BeforeEach
    void setUp() {
        ownerId = UUID.randomUUID();
        bench = ExercisePersister.persistBenchPress(em);
    }

    private void 운동을_마친다(UUID userId, String endedAt) {
        Instant end = Instant.parse(endedAt);
        WorkoutPersister.persistBenchWorkoutAt(em, userId, bench, end.minusSeconds(3900), end);
    }

    private List<ExerciseLoad> 운동별_세트_수() {
        return workoutExerciseSetRepository.findExerciseLoadsByUserIdAndEndedAtBetween(
                ownerId, 최근_여드레.from(), 최근_여드레.to());
    }

    @Nested
    class 구간_안_세트를_운동별로_접는다 {

        @Test
        void 종목의_세트_수를_운동_종료_시각과_함께_돌려준다() {
            운동을_마친다(ownerId, "2026-09-19T10:00:00Z");

            List<ExerciseLoad> loads = 운동별_세트_수();

            assertThat(loads).singleElement()
                    .satisfies(load -> {
                        assertThat(load.exerciseId()).isEqualTo(bench.getId());
                        assertThat(load.endedAt()).isEqualTo(Instant.parse("2026-09-19T10:00:00Z"));
                        assertThat(load.setCount()).isEqualTo(2);
                    });
        }

        @Test
        void 운동이_여럿이면_시각마다_따로_온다() {
            운동을_마친다(ownerId, "2026-09-19T10:00:00Z");
            운동을_마친다(ownerId, "2026-09-17T10:00:00Z");

            List<ExerciseLoad> loads = 운동별_세트_수();

            assertThat(loads).hasSize(2)
                    .extracting(ExerciseLoad::endedAt)
                    .containsExactlyInAnyOrder(
                            Instant.parse("2026-09-19T10:00:00Z"), Instant.parse("2026-09-17T10:00:00Z"));
        }

        @Test
        void 기록이_없으면_빈_목록이다() {
            assertThat(운동별_세트_수()).isEmpty();
        }
    }

    @Nested
    class 구간_밖_기록은_읽지_않는다 {

        @Test
        void 구간보다_먼저_끝난_운동은_빠진다() {
            운동을_마친다(ownerId, "2026-09-11T10:00:00Z");

            assertThat(운동별_세트_수()).isEmpty();
        }

        @Test
        void 남의_기록은_섞이지_않는다() {
            운동을_마친다(UUID.randomUUID(), "2026-09-19T10:00:00Z");

            assertThat(운동별_세트_수()).isEmpty();
        }
    }

    @Nested
    class 종목_최고_기록은_지우지_않은_내_세트_중_비교값이_가장_큰_세트다 {

        @Autowired
        WorkoutRepository workoutRepository;

        private Workout 한_세트_기록(UUID userId, String weight, int reps) {
            Workout workout = new Workout(userId, UUID.randomUUID(), null,
                    Instant.parse("2026-09-19T09:00:00Z"), Instant.parse("2026-09-19T10:05:00Z"), 3600);
            workout.addExercise(bench.getId())
                    .addSet(bench.getExerciseType(), new BigDecimal(weight), reps, null, 60);
            return workoutRepository.save(workout);
        }

        private Optional<WorkoutExerciseSet> 최고_기록() {
            em.flush();
            em.clear();
            return workoutExerciseSetRepository
                    .findFirstByUserIdAndExerciseIdAndRecordValueIsNotNullAndWorkoutExerciseWorkoutDeletedAtIsNullOrderByRecordValueDescCreatedAtAscIdAsc(
                            ownerId, bench.getId());
        }

        @Test
        void 지운_기록과_남의_기록이_더_커도_내_기록에서_고른다() {
            UUID mine = 한_세트_기록(ownerId, "60.00", 10).getId();
            WorkoutPersister.deleteWorkout(em, 한_세트_기록(ownerId, "100.00", 10).getId());
            한_세트_기록(UUID.randomUUID(), "120.00", 10);

            assertThat(최고_기록()).get()
                    .satisfies(set -> {
                        assertThat(set.getRecordValue()).isEqualByComparingTo("80.00");
                        assertThat(set.getWorkoutExercise().getWorkout().getId()).isEqualTo(mine);
                    });
        }

        @Test
        void 비교값이_같으면_먼저_세운_기록을_고른다() {
            UUID first = 한_세트_기록(ownerId, "60.00", 10).getId();
            한_세트_기록(ownerId, "60.00", 10);

            assertThat(최고_기록()).get()
                    .extracting(set -> set.getWorkoutExercise().getWorkout().getId())
                    .isEqualTo(first);
        }
    }
}
