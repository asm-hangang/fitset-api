package com.fitset.unit.exercise.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.domain.MuscleRole;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.exercise.MuscleFixture;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ExerciseMuscleTest {

    @Nested
    class 종목에_근육을_역할과_함께_매핑할_수_있다 {

        @Test
        void 유효한_값이면_생성된다() {
            // given
            Exercise exercise = ExerciseFixture.benchPress();
            Muscle chest = MuscleFixture.chest();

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
                    ExerciseMuscle.create(null, MuscleFixture.chest(), MuscleRole.PRIMARY))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void muscle이_없으면_INVALID_REQUEST_예외() {
            // when & then
            assertThatThrownBy(() -> ExerciseMuscle.create(ExerciseFixture.benchPress(), null, MuscleRole.PRIMARY))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void role이_없으면_INVALID_REQUEST_예외() {
            // when & then
            assertThatThrownBy(() -> ExerciseMuscle.create(ExerciseFixture.benchPress(), MuscleFixture.chest(), null))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }
}
