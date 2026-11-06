package com.fitset.domain.training.workout.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.admin.domain.DailyWorkout;
import com.fitset.domain.RepositoryTestSupport;
import com.fitset.domain.exercise.Exercise;
import com.fitset.domain.exercise.ExerciseType;
import com.fitset.domain.training.workout.domain.RoutineLastPerformed;
import com.fitset.domain.training.workout.domain.Workout;
import com.fitset.fixture.training.workout.WorkoutFixture;
import java.time.Instant;
import java.time.LocalDate;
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
        return workoutRepository.save(WorkoutFixture.benchWorkoutEntity(userId, routineId, bench.getId(), start, start.plusSeconds(3900))).getId();
    }

    @Nested
    @DisplayName("여러 기록을 한 번에 읽을 때")
    class FindAllByIdIn {

        @Test
        @DisplayName("종목이 여럿이어도 기록은 한 번씩만 온다")
        void returnsEachWorkoutOnceDespiteMultipleExercises() {
            Workout workout = WorkoutFixture.benchWorkoutEntity(me, null, bench.getId());
            workout.addExercise(UUID.randomUUID()).addSet(ExerciseType.REPS_ONLY, null, 12, null, 60);
            UUID twoExercises = workoutRepository.save(workout).getId();
            UUID oneExercise = workoutOf(me, "2026-07-03T09:00:00Z");
            workoutOf(me, "2026-07-04T09:00:00Z");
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
    @DisplayName("일별 운동을 셀 때")
    class FindDailyWorkoutsSince {

        @Test
        @DisplayName("지운 기록과 기준 시각 전 기록은 빠진다")
        void excludesDeletedAndBeforeSince() {
            workoutOf(me, "2026-07-02T16:00:00Z");
            workoutOf(me, "2026-07-03T09:00:00Z");
            workoutOf(other, "2026-07-03T14:59:00Z");
            workoutOf(other, "2026-07-03T15:00:00Z");
            workoutRepository.getByIdAndDeletedAtIsNull(workoutOf(other, "2026-07-03T10:00:00Z")).delete();
            workoutOf(me, "2026-06-30T09:00:00Z");

            assertThat(workoutRepository.findDailyWorkoutsSince(Instant.parse("2026-07-01T00:00:00Z")))
                    .containsExactlyInAnyOrder(
                            new DailyWorkout(LocalDate.parse("2026-07-03"), 3, 2),
                            new DailyWorkout(LocalDate.parse("2026-07-04"), 1, 1));
        }
    }

    @Nested
    @DisplayName("운동한 날을 조회할 때")
    class FindStartedAtByUserId {

        @Test
        @DisplayName("지운 기록과 남의 기록은 빠진다")
        void excludesDeletedAndOthers() {
            workoutOf(me, "2026-07-03T09:00:00Z");
            workoutRepository.getByIdAndDeletedAtIsNull(workoutOf(me, "2026-07-04T09:00:00Z")).delete();
            workoutOf(other, "2026-07-05T09:00:00Z");

            assertThat(workoutRepository.findStartedAtByUserId(me)).containsExactly(Instant.parse("2026-07-03T09:00:00Z"));
        }
    }

    @Nested
    @DisplayName("루틴으로 기록을 조회할 때")
    class FindByRoutine {

        @Test
        @DisplayName("고른 루틴만 지운 기록을 빼고 센다")
        void countsSelectedRoutinesExcludingDeleted() {
            UUID routine = UUID.randomUUID();
            UUID unselected = UUID.randomUUID();
            routineWorkoutOf(me, routine, "2026-07-03T09:00:00Z");
            routineWorkoutOf(me, routine, "2026-07-05T09:00:00Z");
            workoutRepository.getByIdAndDeletedAtIsNull(routineWorkoutOf(me, routine, "2026-07-07T09:00:00Z")).delete();
            routineWorkoutOf(me, unselected, "2026-07-08T09:00:00Z");

            assertThat(workoutRepository.findLastPerformedByRoutineIdIn(List.of(routine)))
                    .containsExactly(new RoutineLastPerformed(routine, Instant.parse("2026-07-05T09:00:00Z")));
        }

        @Test
        @DisplayName("그 루틴으로 한 기록만 읽는다")
        void readsOnlyWorkoutsOfRoutine() {
            UUID routine = UUID.randomUUID();
            UUID kept = UUID.randomUUID();
            UUID linkedId = routineWorkoutOf(me, routine, "2026-07-03T09:00:00Z");
            routineWorkoutOf(me, kept, "2026-07-04T09:00:00Z");
            workoutOf(me, "2026-07-05T09:00:00Z");

            assertThat(workoutRepository.findAllByRoutineId(routine))
                    .extracting(Workout::getId)
                    .containsExactly(linkedId);
        }
    }
}
