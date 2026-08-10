package com.fitset.unit.workout.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.domain.Difficulty;
import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.domain.Instruction;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutExercisePlan;
import com.fitset.workout.domain.WorkoutSetPlan;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class WorkoutTest {

    private static final Instant STARTED = Instant.parse("2026-07-03T09:00:00Z");
    private static final Instant ENDED = Instant.parse("2026-07-03T10:05:00Z");

    private Exercise exerciseOf(ExerciseType type) {
        return Exercise.create(
                "종목",
                "slug-" + type,
                Difficulty.BEGINNER,
                type,
                Equipment.create("barbell", "바벨"),
                List.of(new Instruction(1, "설명")));
    }

    private WorkoutSetPlan set() {
        return new WorkoutSetPlan(new BigDecimal("60.00"), 10, 45, 90);
    }

    private WorkoutExercisePlan plan(List<WorkoutSetPlan> sets) {
        return plan(ExerciseType.WEIGHT_AND_REPS, sets);
    }

    private WorkoutExercisePlan plan(ExerciseType type, List<WorkoutSetPlan> sets) {
        return new WorkoutExercisePlan(exerciseOf(type), sets);
    }

    private void create(Instant startedAt, Instant endedAt, int active, List<WorkoutExercisePlan> plans) {
        Workout.create(UUID.randomUUID(), null, startedAt, endedAt, active, plans);
    }

    @Nested
    class 사용자는_본인_세션만_접근할_수_있다 {

        @Test
        void 소유자가_아니면_WORKOUT_FORBIDDEN_예외() {
            Workout workout = Workout.create(UUID.randomUUID(), null, STARTED, ENDED, 3600);

            assertThatThrownBy(() -> workout.verifyOwner(UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.WORKOUT_FORBIDDEN);
        }
    }

    @Nested
    class 세션은_시작한_루틴을_참조한다 {

        @Test
        void 루틴_없이_커밋하면_routineId가_null() {
            Workout workout = Workout.create(
                    UUID.randomUUID(), null, STARTED, ENDED, 3600, List.of(plan(List.of(set()))));

            assertThat(workout.getRoutineId()).isNull();
        }

        @Test
        void 루틴으로_커밋하면_routineId가_보존된다() {
            UUID routineId = UUID.randomUUID();

            Workout workout = Workout.create(
                    UUID.randomUUID(), routineId, STARTED, ENDED, 3600, List.of(plan(List.of(set()))));

            assertThat(workout.getRoutineId()).isEqualTo(routineId);
        }

        @Test
        void 스냅샷을_교체하면_routineId도_갱신된다() {
            Workout workout = Workout.create(
                    UUID.randomUUID(), UUID.randomUUID(), STARTED, ENDED, 3600, List.of(plan(List.of(set()))));
            UUID changed = UUID.randomUUID();

            workout.replaceSnapshot(changed, STARTED, ENDED, 3600, List.of(plan(List.of(set()))));

            assertThat(workout.getRoutineId()).isEqualTo(changed);
        }
    }

    @Nested
    class 세션_시간_규칙 {

        @Test
        void endedAt이_startedAt보다_이르면_INVALID_REQUEST() {
            assertThatThrownBy(() -> create(ENDED, STARTED, 3600, List.of(plan(List.of(set())))))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void startedAt이_없으면_INVALID_REQUEST() {
            assertThatThrownBy(() -> create(null, ENDED, 3600, List.of(plan(List.of(set())))))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void endedAt이_없으면_INVALID_REQUEST() {
            assertThatThrownBy(() -> create(STARTED, null, 3600, List.of(plan(List.of(set())))))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void activeDurationSeconds가_음수면_INVALID_REQUEST() {
            assertThatThrownBy(() -> create(STARTED, ENDED, -1, List.of(plan(List.of(set())))))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        // 순수 운동 시간은 경과 시간과 별개라, 한 세트도 안 센 세션은 0 이 정상이다.
        @Test
        void activeDurationSeconds가_0이면_통과한다() {
            assertThatCode(() -> create(STARTED, ENDED, 0, List.of(plan(List.of(set())))))
                    .doesNotThrowAnyException();
        }

        @Test
        void 스냅샷_교체도_같은_시간_규칙을_적용한다() {
            Workout workout = Workout.create(
                    UUID.randomUUID(), null, STARTED, ENDED, 3600, List.of(plan(List.of(set()))));

            assertThatThrownBy(() ->
                    workout.replaceSnapshot(null, ENDED, STARTED, 3600, List.of(plan(List.of(set())))))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 세트_실측값은_종목_타입에_따라_필수_필드가_다르다 {

        @Test
        void WEIGHT_AND_REPS는_무게와_횟수가_있어야_한다() {
            assertThatCode(() -> create(STARTED, ENDED, 3600, List.of(
                            plan(ExerciseType.WEIGHT_AND_REPS, List.of(new WorkoutSetPlan(new BigDecimal("60.00"), 10, null, null))))))
                    .doesNotThrowAnyException();
            assertThatThrownBy(() -> create(STARTED, ENDED, 3600, List.of(
                            plan(ExerciseType.WEIGHT_AND_REPS, List.of(new WorkoutSetPlan(null, 10, null, null))))))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
            assertThatThrownBy(() -> create(STARTED, ENDED, 3600, List.of(
                            plan(ExerciseType.WEIGHT_AND_REPS, List.of(new WorkoutSetPlan(new BigDecimal("60.00"), 0, null, null))))))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void REPS_ONLY는_횟수가_있어야_한다() {
            assertThatCode(() -> create(STARTED, ENDED, 3600, List.of(
                            plan(ExerciseType.REPS_ONLY, List.of(new WorkoutSetPlan(null, 15, null, null))))))
                    .doesNotThrowAnyException();
            assertThatThrownBy(() -> create(STARTED, ENDED, 3600, List.of(
                            plan(ExerciseType.REPS_ONLY, List.of(new WorkoutSetPlan(null, null, null, null))))))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void DURATION은_수행_시간이_있어야_한다() {
            assertThatCode(() -> create(STARTED, ENDED, 3600, List.of(
                            plan(ExerciseType.DURATION, List.of(new WorkoutSetPlan(null, null, 60, null))))))
                    .doesNotThrowAnyException();
            assertThatThrownBy(() -> create(STARTED, ENDED, 3600, List.of(
                            plan(ExerciseType.DURATION, List.of(new WorkoutSetPlan(null, null, null, null))))))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 종목_세트_개수_제한 {

        @Test
        void 종목이_100개를_초과하면_INVALID_REQUEST() {
            List<WorkoutExercisePlan> plans = Collections.nCopies(101, plan(List.of(set())));

            assertThatThrownBy(() -> create(STARTED, ENDED, 3600, plans))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void 세트가_100개를_초과하면_INVALID_REQUEST() {
            List<WorkoutSetPlan> sets = Collections.nCopies(101, set());

            assertThatThrownBy(() -> create(STARTED, ENDED, 3600, List.of(plan(sets))))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void 종목이_비면_INVALID_REQUEST() {
            assertThatThrownBy(() -> create(STARTED, ENDED, 3600, List.of()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void 세트가_비면_INVALID_REQUEST() {
            assertThatThrownBy(() -> create(STARTED, ENDED, 3600, List.of(plan(List.of()))))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }
}
