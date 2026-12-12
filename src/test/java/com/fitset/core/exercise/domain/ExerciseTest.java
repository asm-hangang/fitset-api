package com.fitset.core.exercise.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("종목")
class ExerciseTest {

    @Nested
    @DisplayName("종목을 고칠 때")
    class Update {

        @Test
        @DisplayName("255자면 바뀐다")
        void updatesAtTwoHundredFiftyFive() {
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
        @DisplayName("설명 단계 순서가 1부터 이어지지 않으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenStepOrderNotSequential() {
            Exercise exercise = ExerciseFixture.benchPressEntity(UUID.randomUUID());
            List<Instruction> skipped = List.of(new Instruction(1, "첫 단계"), new Instruction(3, "셋째 단계"));
            List<Instruction> fromZero = List.of(new Instruction(0, "첫 단계"));

            assertThatThrownBy(() -> exercise.update("벤치프레스", Difficulty.INTERMEDIATE, UUID.randomUUID(), skipped))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThatThrownBy(() -> exercise.update("벤치프레스", Difficulty.INTERMEDIATE, UUID.randomUUID(), fromZero))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("255자를 넘으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenNameOverLimit() {
            Exercise exercise = ExerciseFixture.benchPressEntity(UUID.randomUUID());

            assertThatThrownBy(() -> exercise.update(
                            "가".repeat(256),
                            Difficulty.INTERMEDIATE,
                            UUID.randomUUID(),
                            ExerciseFixture.instructions()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    @DisplayName("근육 매핑을 바꿀 때")
    class ReplaceMuscles {

        private final UUID chestId = UUID.randomUUID();
        private final UUID tricepsId = UUID.randomUUID();
        private final UUID shoulderId = UUID.randomUUID();

        @Test
        @DisplayName("주동근과 협력근으로 매핑을 만든다")
        void createsMappingsFromPrimaryAndSecondary() {
            Exercise exercise = ExerciseFixture.benchPressEntity(UUID.randomUUID());

            exercise.replaceMuscles(List.of(chestId), List.of(tricepsId));

            assertThat(exercise.getMuscles())
                    .extracting(ExerciseMuscle::getMuscleId, ExerciseMuscle::getRole)
                    .containsExactly(tuple(chestId, MuscleRole.PRIMARY), tuple(tricepsId, MuscleRole.SECONDARY));
            assertThat(exercise.muscleIdsOf(MuscleRole.PRIMARY)).containsExactly(chestId);
            assertThat(exercise.muscleIds()).containsExactlyInAnyOrder(chestId, tricepsId);
        }

        @Test
        @DisplayName("그대로 남는 매핑은 두고 빠진 매핑만 지우고 새 매핑만 더한다")
        void keepsRemainingRemovesMissingAndAddsNew() {
            Exercise exercise = ExerciseFixture.benchPressEntity(UUID.randomUUID());
            exercise.replaceMuscles(List.of(chestId), List.of(tricepsId));
            ExerciseMuscle chestMapping = exercise.getMuscles().getFirst();

            exercise.replaceMuscles(List.of(chestId), List.of(shoulderId));

            assertThat(exercise.getMuscles())
                    .extracting(ExerciseMuscle::getMuscleId, ExerciseMuscle::getRole)
                    .containsExactly(tuple(chestId, MuscleRole.PRIMARY), tuple(shoulderId, MuscleRole.SECONDARY));
            assertThat(exercise.getMuscles().getFirst()).isSameAs(chestMapping);
        }

        @Test
        @DisplayName("같은 근육이 주동근과 협력근에 함께 있으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenMuscleInBothRoles() {
            Exercise exercise = ExerciseFixture.benchPressEntity(UUID.randomUUID());

            assertThatThrownBy(() -> exercise.replaceMuscles(List.of(chestId), List.of(chestId, tricepsId)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
