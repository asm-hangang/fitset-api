package com.fitset.core.training.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.ExerciseType;
import com.fitset.core.support.RepositoryTestSupport;
import com.fitset.core.training.domain.RoutineLastPerformed;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutExercise;
import com.fitset.core.training.domain.WorkoutPeriod;
import com.fitset.fixture.training.WorkoutFixture;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("운동 기록 리포지토리")
class WorkoutRepositoryTest extends RepositoryTestSupport {

    private final UUID me = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private Exercise bench;

    @BeforeEach
    void setUp() {
        bench = saveBenchPress();
    }

    private UUID workoutOf(UUID userId, String startedAt) {
        return routineWorkoutOf(userId, null, startedAt);
    }

    private UUID routineWorkoutOf(UUID userId, UUID routineId, String startedAt) {
        Instant start = Instant.parse(startedAt);
        return workoutRepository
                .save(WorkoutFixture.benchWorkoutEntity(
                        userId, routineId, bench.getId(), start, start.plusSeconds(3900)))
                .getId();
    }

    @Test
    @DisplayName("피드 운동 20건의 종목과 세트는 두 번의 쿼리로 읽는다")
    void batchesFeedSets() {
        var ids = new ArrayList<UUID>();
        for (int i = 0; i < 20; i++) ids.add(workoutOf(me, "2026-07-03T09:00:00Z"));
        assertQueryCount(2, () -> assertThat(workoutRepository.findAllWithExercisesByIdIn(ids))
                .hasSize(20)
                .allSatisfy(workout -> assertThat(workout.setCount()).isPositive()));
    }

    @Test
    @DisplayName("운동 상세의 종목과 세트와 심박을 세 번의 쿼리로 읽는다")
    void loadsDetail() {
        UUID id = workoutOf(me, "2026-07-03T09:00:00Z");
        assertQueryCount(3, () -> {
            Workout workout = workoutRepository
                    .findWithExercisesByIdAndDeletedAtIsNull(id)
                    .orElseThrow();
            assertThat(workout.setCount()).isPositive();
            assertThat(workout.heartRate()).isNull();
        });
    }

    @Nested
    @DisplayName("여러 기록을 한 번에 읽을 때")
    class FindAllWithExercisesByIdIn {

        @Test
        @DisplayName("종목이 여럿이어도 기록은 한 번씩만 온다")
        void returnsEachWorkoutOnceDespiteMultipleExercises() {
            var sets = List.of(new WorkoutExercise.SetSpec(null, 12, null, 60));
            Workout workout = new Workout(
                    me,
                    UUID.randomUUID(),
                    null,
                    new WorkoutPeriod(
                            WorkoutFixture.STARTED_AT,
                            WorkoutFixture.ENDED_AT,
                            WorkoutFixture.ACTIVE_DURATION_SECONDS,
                            WorkoutFixture.ENDED_AT),
                    List.of(
                            new WorkoutExercise.Spec(bench.getId(), bench.getExerciseType(), sets),
                            new WorkoutExercise.Spec(UUID.randomUUID(), ExerciseType.REPS_ONLY, sets)));
            UUID twoExercises = workoutRepository.save(workout).getId();
            UUID oneExercise = workoutOf(me, "2026-07-03T09:00:00Z");
            workoutOf(me, "2026-07-04T09:00:00Z");
            em.flush();
            em.clear();

            List<Workout> workouts = workoutRepository.findAllWithExercisesByIdIn(List.of(twoExercises, oneExercise));

            assertThat(workouts).extracting(Workout::getId).containsExactlyInAnyOrder(twoExercises, oneExercise);
            assertThat(workouts)
                    .filteredOn(found -> found.getId().equals(twoExercises))
                    .singleElement()
                    .satisfies(found -> assertThat(found.getExercises()).hasSize(2));
        }
    }

    @Nested
    @DisplayName("운동한 날을 조회할 때")
    class FindStartedAtByUserId {

        @Test
        @DisplayName("지운 기록과 남의 기록은 빠진다")
        void excludesDeletedAndOthers() {
            workoutOf(me, "2026-07-03T09:00:00Z");
            workoutRepository
                    .findByIdAndDeletedAtIsNull(workoutOf(me, "2026-07-04T09:00:00Z"))
                    .orElseThrow()
                    .deleteBy(me, Instant.now());
            workoutOf(other, "2026-07-05T09:00:00Z");

            assertThat(workoutRepository.findStartedAtByUserId(me))
                    .containsExactly(Instant.parse("2026-07-03T09:00:00Z"));
        }
    }

    @Nested
    @DisplayName("루틴으로 기록을 조회할 때")
    class FindByRoutine {

        @Test
        @DisplayName("선택한 루틴에서 본인이 지우지 않은 마지막 운동만 센다")
        void countsSelectedRoutinesExcludingDeleted() {
            UUID routine = UUID.randomUUID();
            UUID unselected = UUID.randomUUID();
            routineWorkoutOf(me, routine, "2026-07-03T09:00:00Z");
            routineWorkoutOf(me, routine, "2026-07-05T09:00:00Z");
            workoutRepository
                    .findByIdAndDeletedAtIsNull(routineWorkoutOf(me, routine, "2026-07-07T09:00:00Z"))
                    .orElseThrow()
                    .deleteBy(me, Instant.now());
            routineWorkoutOf(other, routine, "2026-07-09T09:00:00Z");
            routineWorkoutOf(me, unselected, "2026-07-08T09:00:00Z");

            assertThat(workoutRepository.findLastPerformedByUserAndRoutines(me, List.of(routine)))
                    .containsExactly(new RoutineLastPerformed(routine, Instant.parse("2026-07-05T09:00:00Z")));
        }

        @Test
        @DisplayName("해당 루틴으로 한 기록만 연결을 끊고 동기화 시각을 갱신한다")
        void readsOnlyWorkoutsOfRoutine() {
            UUID routine = UUID.randomUUID();
            UUID kept = UUID.randomUUID();
            UUID linkedId = routineWorkoutOf(me, routine, "2026-07-03T09:00:00Z");
            routineWorkoutOf(me, kept, "2026-07-04T09:00:00Z");
            workoutOf(me, "2026-07-05T09:00:00Z");

            Instant now = Instant.parse("2026-10-01T00:00:00Z");
            assertThat(workoutRepository.unlinkRoutine(routine, now)).isEqualTo(1);
            Workout updated = workoutRepository.findById(linkedId).orElseThrow();
            assertThat(updated.getRoutineId()).isNull();
            assertThat(updated.getUpdatedAt()).isEqualTo(now);
        }
    }
}
