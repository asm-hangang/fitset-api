package com.fitset.api.routine.controller.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.api.routine.usecase.CreateRoutineUseCase;
import com.fitset.api.routine.usecase.mapper.CreateRoutineMapper;
import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.routine.RoutineSet;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * 요청 계약은 값이 비었는지만 본다. 값 범위·개수는 도메인 규칙이라 RoutineTest 가 덮는다.
 */
class CreateRoutineRequestTest {

    // 메시지 보간은 확인 대상이 아니라 EL 구현 없이 돌린다.
    private static final Validator VALIDATOR = Validation.byDefaultProvider()
            .configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory()
            .getValidator();

    private static CreateRoutineRequest 요청(List<CreateRoutineUseCase.Input.Exercise> exercises) {
        return new CreateRoutineRequest(UUID.randomUUID(), "가슴·삼두 루틴 A", false, exercises);
    }

    private static CreateRoutineUseCase.Input.Exercise 종목(List<CreateRoutineUseCase.Input.Exercise.Set> sets) {
        return new CreateRoutineUseCase.Input.Exercise(UUID.randomUUID(), sets);
    }

    private static CreateRoutineUseCase.Input.Exercise.Set 세트(String weight, Integer reps, Integer duration) {
        return new CreateRoutineUseCase.Input.Exercise.Set(weight == null ? null : new BigDecimal(weight), reps, duration);
    }

    @Nested
    class 루틴은_종목을_1개_이상_가진다 {

        @Test
        void 종목이_비면_거른다() {
            assertThat(VALIDATOR.validate(요청(List.of()))).isNotEmpty();
        }

        @Test
        void 한_개면_통과한다() {
            assertThat(VALIDATOR.validate(요청(List.of(종목(List.of(세트("60.00", 10, null))))))).isEmpty();
        }
    }

    @Nested
    class 종목은_세트를_1개_이상_가진다 {

        @Test
        void 세트가_비면_거른다() {
            assertThat(VALIDATOR.validate(요청(List.of(종목(List.of()))))).isNotEmpty();
        }

        @Test
        void 종목_ID가_없으면_거른다() {
            CreateRoutineRequest request = 요청(List.of(new CreateRoutineUseCase.Input.Exercise(null, List.of(세트("60.00", 10, null)))));

            assertThat(VALIDATOR.validate(request)).isNotEmpty();
        }
    }

    @Nested
    class 루틴_이름은_비어있을_수_없다 {

        @Test
        void 이름이_비면_거른다() {
            CreateRoutineRequest request = new CreateRoutineRequest(UUID.randomUUID(),
                    " ", false, List.of(종목(List.of(세트("60.00", 10, null)))));

            assertThat(VALIDATOR.validate(request)).isNotEmpty();
        }
    }

    @Nested
    class 생략된_값은_루틴으로_옮길_때_채운다 {

        @Test
        void 보내지_않은_계획값은_0으로_채운다() {
            // given
            CreateRoutineRequest request = 요청(List.of(종목(List.of(세트(null, null, null)))));

            // when
            Routine routine = CreateRoutineMapper.toRoutine(request.toInput(UUID.randomUUID()));

            // then
            RoutineSet set = routine.getExercises().getFirst().getSets().getFirst();
            assertThat(set.getDefaultWeight()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(set.getTargetReps()).isZero();
            assertThat(set.getTargetDuration()).isZero();
        }

        @Test
        void isAiGenerated가_null이면_false로_채운다() {
            // given
            CreateRoutineRequest request = new CreateRoutineRequest(UUID.randomUUID(),
                    "가슴·삼두 루틴 A", null, List.of(종목(List.of(세트("60.00", 10, null)))));

            // when & then
            assertThat(CreateRoutineMapper.toRoutine(request.toInput(UUID.randomUUID())).isAiGenerated()).isFalse();
        }
    }
}
