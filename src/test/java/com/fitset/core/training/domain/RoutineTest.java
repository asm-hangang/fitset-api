package com.fitset.core.training.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("루틴")
class RoutineTest {

    private Routine routine(UUID ownerId) {
        return new Routine(ownerId, UUID.randomUUID(), "가슴·삼두 루틴 A", false);
    }

    @Nested
    @DisplayName("소유자를 확인할 때")
    class VerifyOwner {

        @Test
        @DisplayName("소유자가 아니면 ROUTINE_FORBIDDEN 예외가 발생한다")
        void forbiddenWhenNotOwner() {
            Routine routine = routine(UUID.randomUUID());

            assertThatThrownBy(() -> routine.editBy(UUID.randomUUID()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_FORBIDDEN);
            assertThatThrownBy(() -> routine.deleteBy(UUID.randomUUID()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_FORBIDDEN);
            assertThat(routine.getDeletedAt()).isNull();
        }

        @Test
        @DisplayName("소유자가 요청하면 통과한다")
        void passesWhenOwner() {
            UUID ownerId = UUID.randomUUID();
            Routine routine = routine(ownerId);

            assertThatCode(() -> routine.verifyOwner(ownerId)).doesNotThrowAnyException();
        }
    }

    @Nested
    @DisplayName("종목을 담을 때")
    class AddExercise {

        @Test
        @DisplayName("백 개까지는 담긴다")
        void acceptsUpToHundred() {
            Routine routine = new Routine(UUID.randomUUID(), UUID.randomUUID(), "가슴·삼두 루틴 A", false);

            assertThatCode(() -> {
                        for (int i = 0; i < 100; i++) {
                            routine.addExercise(UUID.randomUUID());
                        }
                    })
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("백한 번째 종목은 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestOnHundredFirstExercise() {
            Routine routine = new Routine(UUID.randomUUID(), UUID.randomUUID(), "가슴·삼두 루틴 A", false);
            for (int i = 0; i < 100; i++) {
                routine.addExercise(UUID.randomUUID());
            }

            assertThatThrownBy(() -> routine.addExercise(UUID.randomUUID()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    @DisplayName("세트를 담을 때")
    class AddSet {

        @Test
        @DisplayName("백한 번째 세트는 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestOnHundredFirstSet() {
            RoutineExercise exercise = new Routine(UUID.randomUUID(), UUID.randomUUID(), "가슴·삼두 루틴 A", false)
                    .addExercise(UUID.randomUUID());
            for (int i = 0; i < 100; i++) {
                exercise.addSet(BigDecimal.ZERO, 10, 0);
            }

            assertThatThrownBy(() -> exercise.addSet(BigDecimal.ZERO, 10, 0))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    @DisplayName("세트 계획값을 정할 때")
    class SetPlanValues {

        private RoutineExercise exercise() {
            return new Routine(UUID.randomUUID(), UUID.randomUUID(), "가슴·삼두 루틴 A", false)
                    .addExercise(UUID.randomUUID());
        }

        @Test
        @DisplayName("무게가 음수면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenNegativeWeight() {
            assertThatThrownBy(() -> exercise().addSet(new BigDecimal("-1.00"), 10, 0))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("횟수가 음수면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenNegativeReps() {
            assertThatThrownBy(() -> exercise().addSet(BigDecimal.ZERO, -1, 0))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("목표 시간이 음수면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenNegativeDuration() {
            assertThatThrownBy(() -> exercise().addSet(BigDecimal.ZERO, 10, -1))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("무게 1000kg·횟수 1000·시간 86400초까지는 담긴다")
        void acceptsUpperBounds() {
            assertThatCode(() -> exercise().addSet(new BigDecimal("1000.00"), 1000, 86_400))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("무게·횟수·시간이 상한을 넘으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenOverUpperBounds() {
            assertThatThrownBy(() -> exercise().addSet(new BigDecimal("1000.01"), 10, 0))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThatThrownBy(() -> exercise().addSet(BigDecimal.ZERO, 1001, 0))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThatThrownBy(() -> exercise().addSet(BigDecimal.ZERO, 10, 86_401))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("전부 0 이면 통과한다")
        void passesWhenAllZero() {
            assertThatCode(() -> exercise().addSet(BigDecimal.ZERO, 0, 0)).doesNotThrowAnyException();
        }
    }

    @Nested
    @DisplayName("지웠는지 확인할 때")
    class VerifyNotDeleted {

        @Test
        @DisplayName("지웠으면 ROUTINE_DELETED 예외가 발생한다")
        void routineDeletedWhenDeleted() {
            Routine routine = routine(UUID.randomUUID());
            routine.deleteBy(routine.getUserId());

            assertThatThrownBy(routine::verifyNotDeleted)
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_DELETED);
        }

        @Test
        @DisplayName("지우지 않았으면 통과한다")
        void passesWhenNotDeleted() {
            Routine routine = routine(UUID.randomUUID());

            assertThatCode(routine::verifyNotDeleted).doesNotThrowAnyException();
        }
    }

    @Nested
    @DisplayName("루틴을 고칠 때")
    class Update {

        @Test
        @DisplayName("새 세트가 잘못되면 기존 이름과 종목을 유지한다")
        void preservesRoutineOnFailure() {
            Routine routine = routine(UUID.randomUUID());
            RoutineExercise original = routine.addExercise(UUID.randomUUID());
            original.addSet(BigDecimal.TEN, 5, 0);
            var invalid = new RoutineExercise.Spec(
                    UUID.randomUUID(), List.of(new RoutineExercise.SetSpec(BigDecimal.TEN, -1, 0)));
            assertThatThrownBy(() -> routine.editBy(routine.getUserId()).update("변경", true, List.of(invalid)))
                    .isInstanceOf(FitsetErrorResponseException.class);
            assertThat(routine.getName()).isEqualTo("가슴·삼두 루틴 A");
            assertThat(routine.getExercises()).containsExactly(original);
            assertThatThrownBy(() -> routine.getExercises().clear()).isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> original.getSets().clear()).isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        @DisplayName("새 루틴의 이름·AI 생성 여부·종목·세트를 그대로 옮긴다")
        void copiesNameAiFlagExercisesAndSets() {
            // given
            Routine routine = new Routine(UUID.randomUUID(), UUID.randomUUID(), "가슴·삼두 루틴 A", false);
            routine.addExercise(UUID.randomUUID()).addSet(new BigDecimal("60.00"), 10, 0);
            UUID squatId = UUID.randomUUID();
            UUID plankId = UUID.randomUUID();
            routine.editBy(routine.getUserId())
                    .update(
                            "하체 루틴",
                            true,
                            List.of(
                                    new RoutineExercise.Spec(
                                            squatId,
                                            List.of(
                                                    new RoutineExercise.SetSpec(new BigDecimal("100.00"), 5, 0),
                                                    new RoutineExercise.SetSpec(new BigDecimal("90.00"), 8, 0))),
                                    new RoutineExercise.Spec(
                                            plankId, List.of(new RoutineExercise.SetSpec(BigDecimal.ZERO, 0, 60)))));

            // then
            assertThat(routine.getName()).isEqualTo("하체 루틴");
            assertThat(routine.isAiGenerated()).isTrue();
            assertThat(routine.exerciseIds()).containsExactlyInAnyOrder(squatId, plankId);
            assertThat(routine.setCount()).isEqualTo(3);
            assertThat(routine.getExercises().getFirst().getSets())
                    .extracting(RoutineSet::getDefaultWeight, RoutineSet::getTargetReps)
                    .containsExactly(tuple(new BigDecimal("100.00"), 5), tuple(new BigDecimal("90.00"), 8));
        }
    }

    @Nested
    @DisplayName("이름을 정할 때")
    class Name {

        @Test
        @DisplayName("50자면 만들어진다")
        void createdAtFifty() {
            assertThatCode(() -> new Routine(UUID.randomUUID(), UUID.randomUUID(), "가".repeat(50), false))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("50자를 넘으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenNameOverLimit() {
            assertThatThrownBy(() -> new Routine(UUID.randomUUID(), UUID.randomUUID(), "가".repeat(51), false))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
