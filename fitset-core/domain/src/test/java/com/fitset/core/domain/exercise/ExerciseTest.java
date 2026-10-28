package com.fitset.core.domain.exercise;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.exercise.ExerciseFixture;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ExerciseTest {

    @Nested
    class 관리자는_종목_이름을_255자까지_고칠_수_있다 {

        @Test
        void 이백오십오자면_바뀐다() {
            Exercise exercise = ExerciseFixture.benchPressEntity(UUID.randomUUID());
            UUID equipmentId = UUID.randomUUID();
            List<Instruction> instructions = List.of(new Instruction(1, "가슴을 펴고 바를 내린다."));

            exercise.update("가".repeat(255), Difficulty.ADVANCED, equipmentId, instructions);

            assertThat(exercise.getName()).isEqualTo("가".repeat(255));
            assertThat(exercise.getDifficulty()).isEqualTo(Difficulty.ADVANCED);
            assertThat(exercise.getEquipmentId()).isEqualTo(equipmentId);
            assertThat(exercise.getInstructions()).isEqualTo(instructions);
        }

        @Test
        void 이백오십오자를_넘으면_INVALID_REQUEST_예외() {
            Exercise exercise = ExerciseFixture.benchPressEntity(UUID.randomUUID());

            assertThatThrownBy(() -> exercise.update(
                    "가".repeat(256), Difficulty.INTERMEDIATE, UUID.randomUUID(), ExerciseFixture.instructions()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
