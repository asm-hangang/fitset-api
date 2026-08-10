package com.fitset.unit.exercise.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.domain.Difficulty;
import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.domain.Instruction;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.domain.MuscleRole;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ExerciseMuscleTest {

    private static Exercise 벤치프레스() {
        return Exercise.create("바벨 벤치프레스", "barbell-bench-press", Difficulty.INTERMEDIATE,
                ExerciseType.WEIGHT_AND_REPS, Equipment.create("barbell", "바벨"),
                List.of(new Instruction(1, "벤치에 누워 바를 잡는다.")));
    }

    @Nested
    class 종목에_근육을_역할과_함께_매핑할_수_있다 {

        @Test
        void 유효한_값이면_생성된다() {
            // given
            Exercise exercise = 벤치프레스();
            Muscle chest = Muscle.create("chest", "가슴");

            // when
            ExerciseMuscle exerciseMuscle = ExerciseMuscle.create(exercise, chest, MuscleRole.PRIMARY);

            // then
            assertThat(exerciseMuscle.getExercise()).isEqualTo(exercise);
            assertThat(exerciseMuscle.getMuscle()).isEqualTo(chest);
            assertThat(exerciseMuscle.getRole()).isEqualTo(MuscleRole.PRIMARY);
        }

        @Test
        void exercise가_없으면_INVALID_REQUEST_예외() {
            // when & then
            assertThatThrownBy(() ->
                    ExerciseMuscle.create(null, Muscle.create("chest", "가슴"), MuscleRole.PRIMARY))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void muscle이_없으면_INVALID_REQUEST_예외() {
            // when & then
            assertThatThrownBy(() -> ExerciseMuscle.create(벤치프레스(), null, MuscleRole.PRIMARY))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void role이_없으면_INVALID_REQUEST_예외() {
            // when & then
            assertThatThrownBy(() -> ExerciseMuscle.create(벤치프레스(), Muscle.create("chest", "가슴"), null))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }
}
