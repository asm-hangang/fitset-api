package com.fitset.unit.routine.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.domain.Difficulty;
import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.domain.Instruction;
import com.fitset.routine.domain.Routine;
import com.fitset.routine.domain.RoutineExercisePlan;
import com.fitset.routine.domain.RoutineSetPlan;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class RoutineTest {

    private Exercise exerciseOf(ExerciseType type) {
        return Exercise.create(
                "종목",
                "slug-" + type,
                Difficulty.BEGINNER,
                type,
                Equipment.create("barbell", "바벨"),
                List.of(new Instruction(1, "설명")));
    }

    private RoutineExercisePlan planOf(ExerciseType type, List<RoutineSetPlan> sets) {
        return new RoutineExercisePlan(exerciseOf(type), sets);
    }

    private void create(List<RoutineExercisePlan> plans) {
        Routine.create(UUID.randomUUID(), "루틴", false, plans);
    }

    private RoutineSetPlan weightSet() {
        return new RoutineSetPlan(new BigDecimal("60.00"), 10, null);
    }

    @Nested
    class 사용자는_본인_루틴만_조회할_수_있다 {

        @Test
        void 소유자가_아니면_ROUTINE_FORBIDDEN_예외() {
            Routine routine = Routine.create(UUID.randomUUID(), "가슴·삼두 루틴 A");

            assertThatThrownBy(() -> routine.verifyOwner(UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_FORBIDDEN);
        }

        @Test
        void 소유자가_요청하면_통과한다() {
            UUID ownerId = UUID.randomUUID();
            Routine routine = Routine.create(ownerId, "가슴·삼두 루틴 A");

            assertThatCode(() -> routine.verifyOwner(ownerId)).doesNotThrowAnyException();
        }
    }

    @Nested
    class 루틴은_종목을_1개_이상_100개_이하로_가진다 {

        @Test
        void 종목이_100개를_초과하면_INVALID_REQUEST() {
            List<RoutineExercisePlan> plans =
                    Collections.nCopies(101, planOf(ExerciseType.WEIGHT_AND_REPS, List.of(weightSet())));

            assertThatThrownBy(() -> create(plans))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void 종목이_비면_INVALID_REQUEST() {
            assertThatThrownBy(() -> create(List.of()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 종목은_세트를_1개_이상_100개_이하로_가진다 {

        @Test
        void 세트가_100개를_초과하면_INVALID_REQUEST() {
            List<RoutineSetPlan> sets = Collections.nCopies(101, weightSet());

            assertThatThrownBy(() -> create(List.of(planOf(ExerciseType.WEIGHT_AND_REPS, sets))))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void 세트가_비면_INVALID_REQUEST() {
            assertThatThrownBy(() -> create(List.of(planOf(ExerciseType.WEIGHT_AND_REPS, List.of()))))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 세트_계획값은_종목_타입에_따라_필수_필드가_다르다 {

        @Test
        void WEIGHT_AND_REPS는_무게와_횟수가_모두_있어야_한다() {
            assertThatCode(() -> create(List.of(planOf(
                            ExerciseType.WEIGHT_AND_REPS, List.of(new RoutineSetPlan(new BigDecimal("60.00"), 10, null))))))
                    .doesNotThrowAnyException();
            assertThatThrownBy(() -> create(List.of(planOf(
                            ExerciseType.WEIGHT_AND_REPS, List.of(new RoutineSetPlan(null, 10, null))))))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void REPS_ONLY는_횟수가_있어야_한다() {
            assertThatCode(() -> create(List.of(planOf(
                            ExerciseType.REPS_ONLY, List.of(new RoutineSetPlan(null, 15, null))))))
                    .doesNotThrowAnyException();
            assertThatThrownBy(() -> create(List.of(planOf(
                            ExerciseType.REPS_ONLY, List.of(new RoutineSetPlan(null, null, null))))))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void DURATION은_수행_시간이_있어야_한다() {
            assertThatCode(() -> create(List.of(planOf(
                            ExerciseType.DURATION, List.of(new RoutineSetPlan(null, null, 60))))))
                    .doesNotThrowAnyException();
            assertThatThrownBy(() -> create(List.of(planOf(
                            ExerciseType.DURATION, List.of(new RoutineSetPlan(null, null, null))))))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }
}
