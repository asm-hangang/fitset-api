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
import com.fitset.routine.domain.RoutineExercise;
import com.fitset.routine.domain.RoutineSetPlan;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class RoutineExerciseTest {

    private RoutineExercise routineExerciseOf(ExerciseType type) {
        Exercise exercise = Exercise.create(
                "종목",
                "slug-" + type,
                Difficulty.BEGINNER,
                type,
                Equipment.create("barbell", "바벨"),
                List.of(new Instruction(1, "설명")));
        return Routine.create(UUID.randomUUID(), "루틴").addExercise(exercise, 0);
    }

    @Nested
    class 종목은_세트를_1개_이상_100개_이하로_가진다 {

        @Test
        void 세트가_100개를_초과하면_INVALID_REQUEST() {
            RoutineExercise routineExercise = routineExerciseOf(ExerciseType.WEIGHT_AND_REPS);
            List<RoutineSetPlan> setPlans = Collections.nCopies(101, new RoutineSetPlan(new BigDecimal("60.00"), 10, null));

            assertThatThrownBy(() -> routineExercise.addSets(setPlans))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void 세트가_비면_INVALID_REQUEST() {
            RoutineExercise routineExercise = routineExerciseOf(ExerciseType.WEIGHT_AND_REPS);

            assertThatThrownBy(() -> routineExercise.addSets(List.of()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 세트_계획값은_종목_타입에_따라_필수_필드가_다르다 {

        @Test
        void WEIGHT_AND_REPS는_무게와_횟수가_모두_있어야_한다() {
            RoutineExercise routineExercise = routineExerciseOf(ExerciseType.WEIGHT_AND_REPS);

            assertThatCode(() -> routineExercise.addSet(0, new BigDecimal("60.00"), 10, null))
                    .doesNotThrowAnyException();
            assertThatThrownBy(() -> routineExercise.addSet(1, null, 10, null))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void REPS_ONLY는_횟수가_있어야_한다() {
            RoutineExercise routineExercise = routineExerciseOf(ExerciseType.REPS_ONLY);

            assertThatCode(() -> routineExercise.addSet(0, null, 15, null)).doesNotThrowAnyException();
            assertThatThrownBy(() -> routineExercise.addSet(1, null, null, null))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void DURATION은_수행_시간이_있어야_한다() {
            RoutineExercise routineExercise = routineExerciseOf(ExerciseType.DURATION);

            assertThatCode(() -> routineExercise.addSet(0, null, null, 60)).doesNotThrowAnyException();
            assertThatThrownBy(() -> routineExercise.addSet(1, null, null, null))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }
}
