package com.fitset.unit.exercise.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.domain.Difficulty;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.domain.Instruction;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ExerciseTest {

    private static final UUID EQUIPMENT_ID = UUID.randomUUID();

    private static List<Instruction> instructions() {
        return List.of(new Instruction(1, "준비"), new Instruction(2, "수행"));
    }

    @Nested
    class 사용자는_종목을_생성할_수_있다 {

        @Test
        void 이름이_비면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> Exercise.create(
                            " ",
                            "bench-press",
                            Difficulty.INTERMEDIATE,
                            ExerciseType.WEIGHT_AND_REPS,
                            EQUIPMENT_ID,
                            instructions()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void 장비가_없으면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> Exercise.create(
                            "벤치프레스",
                            "bench-press",
                            Difficulty.INTERMEDIATE,
                            ExerciseType.WEIGHT_AND_REPS,
                            null,
                            instructions()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void 기록_방식이_없으면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> Exercise.create(
                            "벤치프레스", "bench-press", Difficulty.INTERMEDIATE, null, EQUIPMENT_ID, instructions()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void 유효한_값이면_생성된다() {
            Exercise exercise = Exercise.create(
                    "벤치프레스",
                    "bench-press",
                    Difficulty.INTERMEDIATE,
                    ExerciseType.WEIGHT_AND_REPS,
                    EQUIPMENT_ID,
                    instructions());

            assertThat(exercise.getName()).isEqualTo("벤치프레스");
            assertThat(exercise.getDifficulty()).isEqualTo(Difficulty.INTERMEDIATE);
            assertThat(exercise.getExerciseType()).isEqualTo(ExerciseType.WEIGHT_AND_REPS);
            assertThat(exercise.getEquipmentId()).isEqualTo(EQUIPMENT_ID);
            assertThat(exercise.getInstructions()).hasSize(2);
        }
    }
}
