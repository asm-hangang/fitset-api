package com.fitset.core.domain.workout;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseType;
import com.fitset.core.domain.fixture.workout.WorkoutFixture;
import com.fitset.core.domain.stats.DailyWorkout;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class WorkoutRepositoryTest extends RepositoryTestSupport {

    private final UUID me = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private Exercise bench;

    @BeforeEach
    void setUp() {
        bench = saveBenchPress();
    }

    private UUID 운동(UUID userId, String startedAt) {
        return 루틴_운동(userId, null, startedAt);
    }

    private UUID 루틴_운동(UUID userId, UUID routineId, String startedAt) {
        Instant start = Instant.parse(startedAt);
        return workoutRepository.save(WorkoutFixture.benchWorkout(userId, routineId, bench.getId(), start, start.plusSeconds(3900))).getId();
    }

    @Nested
    class 여러_기록을_종목과_함께_한_번에_읽는다 {

        @Test
        void 종목이_여럿이어도_기록은_한_번씩만_온다() {
            Workout workout = WorkoutFixture.benchWorkout(me, bench.getId());
            workout.addExercise(UUID.randomUUID()).addSet(ExerciseType.REPS_ONLY, null, 12, null, 60);
            UUID twoExercises = workoutRepository.save(workout).getId();
            UUID oneExercise = 운동(me, "2026-07-03T09:00:00Z");
            운동(me, "2026-07-04T09:00:00Z");
            em.flush();
            em.clear();

            List<Workout> workouts = workoutRepository.findAllByIdIn(List.of(twoExercises, oneExercise));

            assertThat(workouts).extracting(Workout::getId).containsExactlyInAnyOrder(twoExercises, oneExercise);
            assertThat(workouts).filteredOn(found -> found.getId().equals(twoExercises))
                    .singleElement()
                    .satisfies(found -> assertThat(found.getExercises()).hasSize(2));
        }
    }

    @Nested
    class 일별_운동은_KST_날짜로_접어_기록_수와_사람_수를_센다 {

        @Test
        void 지운_기록과_기준_시각_전_기록은_빠진다() {
            운동(me, "2026-07-02T16:00:00Z");
            운동(me, "2026-07-03T09:00:00Z");
            운동(other, "2026-07-03T14:59:00Z");
            운동(other, "2026-07-03T15:00:00Z");
            workoutRepository.getByIdAndDeletedAtIsNull(운동(other, "2026-07-03T10:00:00Z")).delete();
            운동(me, "2026-06-30T09:00:00Z");

            assertThat(workoutRepository.findDailyWorkoutsSince(Instant.parse("2026-07-01T00:00:00Z")))
                    .containsExactlyInAnyOrder(
                            new DailyWorkout(LocalDate.parse("2026-07-03"), 3, 2),
                            new DailyWorkout(LocalDate.parse("2026-07-04"), 1, 1));
        }
    }

    @Nested
    class 운동한_날은_지우지_않은_내_기록의_시작_시각이다 {

        @Test
        void 지운_기록과_남의_기록은_빠진다() {
            운동(me, "2026-07-03T09:00:00Z");
            workoutRepository.getByIdAndDeletedAtIsNull(운동(me, "2026-07-04T09:00:00Z")).delete();
            운동(other, "2026-07-05T09:00:00Z");

            assertThat(workoutRepository.findStartedAtByUserId(me)).containsExactly(Instant.parse("2026-07-03T09:00:00Z"));
        }
    }

    @Nested
    class 루틴의_마지막_수행은_지우지_않은_기록_중_가장_늦게_시작한_때다 {

        @Test
        void 고른_루틴만_지운_기록을_빼고_센다() {
            UUID routine = UUID.randomUUID();
            UUID unselected = UUID.randomUUID();
            루틴_운동(me, routine, "2026-07-03T09:00:00Z");
            루틴_운동(me, routine, "2026-07-05T09:00:00Z");
            workoutRepository.getByIdAndDeletedAtIsNull(루틴_운동(me, routine, "2026-07-07T09:00:00Z")).delete();
            루틴_운동(me, unselected, "2026-07-08T09:00:00Z");

            assertThat(workoutRepository.findLastPerformedByRoutineIdIn(List.of(routine)))
                    .containsExactly(new RoutineLastPerformed(routine, Instant.parse("2026-07-05T09:00:00Z")));
        }

        @Test
        void 루틴을_지우면_그_루틴으로_한_기록만_루틴에서_떼어_낸다() {
            UUID routine = UUID.randomUUID();
            UUID kept = UUID.randomUUID();
            루틴_운동(me, routine, "2026-07-03T09:00:00Z");
            루틴_운동(me, kept, "2026-07-04T09:00:00Z");

            workoutRepository.clearRoutineId(routine, Instant.parse("2026-07-10T09:00:00Z"));

            assertThat(workoutRepository.findLastPerformedByRoutineIdIn(List.of(routine, kept)))
                    .extracting(RoutineLastPerformed::routineId)
                    .containsExactly(kept);
        }

        @Test
        void 루틴에서_떼어_낸_기록만_수정_시각을_넘긴_시각으로_바꾼다() {
            UUID routine = UUID.randomUUID();
            UUID kept = UUID.randomUUID();
            UUID detachedId = 루틴_운동(me, routine, "2026-07-03T09:00:00Z");
            UUID keptId = 루틴_운동(me, kept, "2026-07-04T09:00:00Z");
            em.flush();
            em.clear();
            Instant keptUpdatedAt = workoutRepository.getByIdAndDeletedAtIsNull(keptId).getUpdatedAt();
            Instant clearedAt = Instant.parse("2026-07-10T09:00:00Z");

            workoutRepository.clearRoutineId(routine, clearedAt);
            em.clear();

            Workout detached = workoutRepository.getByIdAndDeletedAtIsNull(detachedId);
            assertThat(detached.getRoutineId()).isNull();
            assertThat(detached.getUpdatedAt()).isEqualTo(clearedAt);
            assertThat(workoutRepository.getByIdAndDeletedAtIsNull(keptId).getUpdatedAt()).isEqualTo(keptUpdatedAt);
        }
    }
}
