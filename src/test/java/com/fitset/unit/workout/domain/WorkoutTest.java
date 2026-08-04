package com.fitset.unit.workout.domain;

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

    private Exercise exercise() {
        return Exercise.create(
                "종목",
                "slug",
                Difficulty.BEGINNER,
                ExerciseType.WEIGHT_AND_REPS,
                Equipment.create("barbell", "바벨"),
                List.of(new Instruction(1, "설명")));
    }

    private WorkoutSetPlan set() {
        return new WorkoutSetPlan(new BigDecimal("60.00"), 10, 45, 90);
    }

    private WorkoutExercisePlan plan(List<WorkoutSetPlan> sets) {
        return new WorkoutExercisePlan(exercise(), sets);
    }

    private void create(Instant startedAt, Instant endedAt, int active, List<WorkoutExercisePlan> plans) {
        Workout.create(UUID.randomUUID(), startedAt, endedAt, active, plans);
    }

    @Nested
    class 사용자는_본인_세션만_접근할_수_있다 {

        @Test
        void 소유자가_아니면_WORKOUT_FORBIDDEN_예외() {
            Workout workout = Workout.create(UUID.randomUUID(), STARTED, ENDED, 3600);

            assertThatThrownBy(() -> workout.verifyOwner(UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.WORKOUT_FORBIDDEN);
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
    }

    @Nested
    class 세트는_무게와_횟수가_필수다 {

        @Test
        void 무게가_없으면_INVALID_REQUEST() {
            assertThatThrownBy(() ->
                    create(STARTED, ENDED, 3600, List.of(plan(List.of(new WorkoutSetPlan(null, 10, 0, 0))))))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void 횟수가_1미만이면_INVALID_REQUEST() {
            assertThatThrownBy(() -> create(
                            STARTED, ENDED, 3600, List.of(plan(List.of(new WorkoutSetPlan(new BigDecimal("60.00"), 0, 0, 0))))))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void 무게와_횟수가_있으면_생성된다() {
            assertThatCode(() -> create(STARTED, ENDED, 3600, List.of(plan(List.of(set())))))
                    .doesNotThrowAnyException();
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
    }
}
