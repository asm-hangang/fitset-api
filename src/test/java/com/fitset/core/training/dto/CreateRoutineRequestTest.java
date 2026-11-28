package com.fitset.core.training.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.training.domain.Routine;
import com.fitset.core.training.domain.RoutineSet;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * 요청 계약은 값이 비었는지만 본다. 값 범위·개수는 도메인 규칙이라 RoutineTest 가 덮는다.
 */
@DisplayName("루틴 생성 요청")
class CreateRoutineRequestTest {

    // 메시지 보간은 확인 대상이 아니라 EL 구현 없이 돌린다.
    private static final Validator VALIDATOR = Validation.byDefaultProvider()
            .configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory()
            .getValidator();

    private static CreateRoutineRequest request(List<CreateRoutineRequest.ExerciseRequest> exercises) {
        return new CreateRoutineRequest(UUID.randomUUID(), "가슴·삼두 루틴 A", false, exercises);
    }

    private static CreateRoutineRequest.ExerciseRequest exercise(List<CreateRoutineRequest.SetRequest> sets) {
        return new CreateRoutineRequest.ExerciseRequest(UUID.randomUUID(), sets);
    }

    private static CreateRoutineRequest.SetRequest set(String weight, Integer reps, Integer duration) {
        return new CreateRoutineRequest.SetRequest(weight == null ? null : new BigDecimal(weight), reps, duration);
    }

    @Nested
    @DisplayName("종목을 검증할 때")
    class Exercises {

        @Test
        @DisplayName("종목이 비면 거른다")
        void rejectsEmptyExercises() {
            assertThat(VALIDATOR.validate(request(List.of()))).isNotEmpty();
        }

        @Test
        @DisplayName("한 개면 통과한다")
        void passesWithOneExercise() {
            assertThat(VALIDATOR.validate(request(List.of(exercise(List.of(set("60.00", 10, null)))))))
                    .isEmpty();
        }
    }

    @Nested
    @DisplayName("세트를 검증할 때")
    class Sets {

        @Test
        @DisplayName("세트가 비면 거른다")
        void rejectsEmptySets() {
            assertThat(VALIDATOR.validate(request(List.of(exercise(List.of())))))
                    .isNotEmpty();
        }

        @Test
        @DisplayName("종목 ID 가 없으면 거른다")
        void rejectsMissingExerciseId() {
            CreateRoutineRequest request =
                    request(List.of(new CreateRoutineRequest.ExerciseRequest(null, List.of(set("60.00", 10, null)))));

            assertThat(VALIDATOR.validate(request)).isNotEmpty();
        }
    }

    @Nested
    @DisplayName("이름을 검증할 때")
    class Name {

        @Test
        @DisplayName("이름이 비면 거른다")
        void rejectsBlankName() {
            CreateRoutineRequest request = new CreateRoutineRequest(
                    UUID.randomUUID(), " ", false, List.of(exercise(List.of(set("60.00", 10, null)))));

            assertThat(VALIDATOR.validate(request)).isNotEmpty();
        }
    }

    @Nested
    @DisplayName("루틴으로 옮길 때")
    class ToRoutine {

        @Test
        @DisplayName("보내지 않은 계획값은 0 으로 채운다")
        void fillsMissingPlanValuesWithZero() {
            // given
            CreateRoutineRequest request = request(List.of(exercise(List.of(set(null, null, null)))));

            // when
            Routine routine = request.toRoutine(UUID.randomUUID());

            // then
            RoutineSet set = routine.getExercises().getFirst().getSets().getFirst();
            assertThat(set.getDefaultWeight()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(set.getTargetReps()).isZero();
            assertThat(set.getTargetDuration()).isZero();
        }

        @Test
        @DisplayName("isAiGenerated 가 null 이면 false 로 채운다")
        void fillsNullAiGeneratedWithFalse() {
            // given
            CreateRoutineRequest request = new CreateRoutineRequest(
                    UUID.randomUUID(), "가슴·삼두 루틴 A", null, List.of(exercise(List.of(set("60.00", 10, null)))));

            // when & then
            assertThat(request.toRoutine(UUID.randomUUID()).isAiGenerated()).isFalse();
        }
    }
}
