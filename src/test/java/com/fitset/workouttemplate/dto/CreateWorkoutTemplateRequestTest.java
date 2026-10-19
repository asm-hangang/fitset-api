package com.fitset.workouttemplate.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.workouttemplate.domain.WorkoutExerciseSetTemplate;
import com.fitset.workouttemplate.domain.WorkoutTemplate;
import com.fitset.workouttemplate.dto.CreateWorkoutTemplateRequest.InnerExerciseRequest;
import com.fitset.workouttemplate.dto.CreateWorkoutTemplateRequest.InnerSetRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * 값 범위·개수 규칙은 도메인이 아니라 요청 계약이 지킨다. 그 계약이 실제로 거르는지 확인한다.
 */
class CreateWorkoutTemplateRequestTest {

    // 메시지 보간은 확인 대상이 아니라 EL 구현 없이 돌린다.
    private static final Validator VALIDATOR = Validation.byDefaultProvider()
            .configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory()
            .getValidator();

    private static CreateWorkoutTemplateRequest 요청(List<InnerExerciseRequest> exercises) {
        return new CreateWorkoutTemplateRequest(UUID.randomUUID(), "가슴·삼두 루틴 A", false, exercises);
    }

    private static InnerExerciseRequest 종목(List<InnerSetRequest> sets) {
        return new InnerExerciseRequest(UUID.randomUUID(), sets);
    }

    private static InnerSetRequest 세트(String weight, Integer reps, Integer duration) {
        return new InnerSetRequest(weight == null ? null : new BigDecimal(weight), reps, duration);
    }

    @Nested
    class 루틴은_종목을_1개_이상_100개_이하로_가진다 {

        @Test
        void 종목이_비면_거른다() {
            assertThat(VALIDATOR.validate(요청(List.of()))).isNotEmpty();
        }

        @Test
        void 종목이_100개를_초과하면_거른다() {
            List<InnerExerciseRequest> tooMany =
                    Stream.generate(() -> 종목(List.of(세트("60.00", 10, null)))).limit(101).toList();

            assertThat(VALIDATOR.validate(요청(tooMany))).isNotEmpty();
        }

        @Test
        void 한_개면_통과한다() {
            assertThat(VALIDATOR.validate(요청(List.of(종목(List.of(세트("60.00", 10, null))))))).isEmpty();
        }
    }

    @Nested
    class 종목은_세트를_1개_이상_100개_이하로_가진다 {

        @Test
        void 세트가_비면_거른다() {
            assertThat(VALIDATOR.validate(요청(List.of(종목(List.of()))))).isNotEmpty();
        }

        @Test
        void 세트가_100개를_초과하면_거른다() {
            List<InnerSetRequest> tooMany = Collections.nCopies(101, 세트("60.00", 10, null));

            assertThat(VALIDATOR.validate(요청(List.of(종목(tooMany))))).isNotEmpty();
        }
    }

    @Nested
    class 세트_계획값은_음수가_아니면_된다 {

        @Test
        void 무게가_음수면_거른다() {
            assertThat(VALIDATOR.validate(요청(List.of(종목(List.of(세트("-1.00", 10, null))))))).isNotEmpty();
        }

        @Test
        void 횟수가_음수면_거른다() {
            assertThat(VALIDATOR.validate(요청(List.of(종목(List.of(세트("60.00", -1, null))))))).isNotEmpty();
        }

        @Test
        void 목표_시간이_음수면_거른다() {
            assertThat(VALIDATOR.validate(요청(List.of(종목(List.of(세트("60.00", 10, -1))))))).isNotEmpty();
        }

        @Test
        void 값이_없으면_통과한다() {
            assertThat(VALIDATOR.validate(요청(List.of(종목(List.of(세트(null, null, null))))))).isEmpty();
        }
    }

    @Nested
    class 루틴_이름은_비어있을_수_없다 {

        @Test
        void 이름이_비면_거른다() {
            CreateWorkoutTemplateRequest request = new CreateWorkoutTemplateRequest(UUID.randomUUID(),
                    " ", false, List.of(종목(List.of(세트("60.00", 10, null)))));

            assertThat(VALIDATOR.validate(request)).isNotEmpty();
        }
    }

    @Nested
    class 생략된_값은_루틴으로_옮길_때_채운다 {

        @Test
        void 보내지_않은_계획값은_0으로_채운다() {
            // given
            CreateWorkoutTemplateRequest request = 요청(List.of(종목(List.of(세트(null, null, null)))));

            // when
            WorkoutTemplate workoutTemplate = request.toWorkoutTemplate(UUID.randomUUID());

            // then
            WorkoutExerciseSetTemplate set =
                    workoutTemplate.getExercises().getFirst().getSets().getFirst();
            assertThat(set.getDefaultWeight()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(set.getTargetReps()).isZero();
            assertThat(set.getTargetDuration()).isZero();
        }

        @Test
        void isAiGenerated가_null이면_false로_채운다() {
            // given
            CreateWorkoutTemplateRequest request = new CreateWorkoutTemplateRequest(UUID.randomUUID(),
                    "가슴·삼두 루틴 A", null, List.of(종목(List.of(세트("60.00", 10, null)))));

            // when & then
            assertThat(request.toWorkoutTemplate(UUID.randomUUID()).isAiGenerated()).isFalse();
        }
    }
}
