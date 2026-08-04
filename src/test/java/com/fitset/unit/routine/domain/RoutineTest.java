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

    private RoutineExercisePlan validPlan() {
        Exercise exercise = Exercise.create(
                "종목",
                "slug",
                Difficulty.BEGINNER,
                ExerciseType.WEIGHT_AND_REPS,
                Equipment.create("barbell", "바벨"),
                List.of(new Instruction(1, "설명")));
        return new RoutineExercisePlan(exercise, List.of(new RoutineSetPlan(new BigDecimal("60.00"), 10, null)));
    }

    @Nested
    class 루틴은_종목을_1개_이상_100개_이하로_가진다 {

        @Test
        void 종목이_100개를_초과하면_INVALID_REQUEST() {
            List<RoutineExercisePlan> plans = Collections.nCopies(101, validPlan());

            assertThatThrownBy(() -> Routine.create(UUID.randomUUID(), "루틴", false, plans))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void 종목이_비면_INVALID_REQUEST() {
            assertThatThrownBy(() -> Routine.create(UUID.randomUUID(), "루틴", false, List.of()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 사용자는_본인_루틴만_조회할_수_있다 {

        @Test
        void 소유자가_아니면_ROUTINE_FORBIDDEN_예외() {
            // given
            UUID ownerId = UUID.randomUUID();
            Routine routine = Routine.create(ownerId, "가슴·삼두 루틴 A");

            // when & then
            assertThatThrownBy(() -> routine.verifyOwner(UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_FORBIDDEN);
        }

        @Test
        void 소유자가_요청하면_통과한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            Routine routine = Routine.create(ownerId, "가슴·삼두 루틴 A");

            // when & then
            assertThatCode(() -> routine.verifyOwner(ownerId)).doesNotThrowAnyException();
        }
    }
}
