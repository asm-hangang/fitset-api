package com.fitset.exercise.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ExerciseTest {

    private static Muscle 가슴() {
        return Muscle.create("가슴", "https://cdn.fitset.app/muscles/chest.webp");
    }

    private static Muscle 삼두() {
        return Muscle.create("삼두", "https://cdn.fitset.app/muscles/triceps.webp");
    }

    @Nested
    class 종목을_생성한다 {

        @Test
        void 필수값이_비면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> Exercise.create(
                    " ", "barbell-bench-press", Difficulty.INTERMEDIATE, "https://cdn/x.webp", null))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void 썸네일이_없으면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> Exercise.create(
                    "바벨 벤치프레스", "barbell-bench-press", Difficulty.INTERMEDIATE, null, null))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void 유효한_값이면_생성된다() {
            Exercise exercise = Exercise.create(
                    "바벨 벤치프레스", "barbell-bench-press", Difficulty.INTERMEDIATE,
                    "https://cdn/x.webp", "https://cdn/x.mp4");

            assertThat(exercise.getName()).isEqualTo("바벨 벤치프레스");
            assertThat(exercise.getDifficulty()).isEqualTo(Difficulty.INTERMEDIATE);
        }
    }

    @Nested
    class 근육을_역할별로_구성한다 {

        @Test
        void 주요_보조_근육이_역할별로_분류된다() {
            Exercise exercise = Exercise.create(
                    "바벨 벤치프레스", "barbell-bench-press", Difficulty.INTERMEDIATE,
                    "https://cdn/x.webp", null);
            Muscle 가슴 = 가슴();
            Muscle 삼두 = 삼두();

            exercise.addMuscle(가슴, MuscleRole.PRIMARY);
            exercise.addMuscle(삼두, MuscleRole.SECONDARY);

            assertThat(exercise.musclesOf(MuscleRole.PRIMARY)).containsExactly(가슴);
            assertThat(exercise.musclesOf(MuscleRole.SECONDARY)).containsExactly(삼두);
        }
    }
}
