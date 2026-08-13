package com.fitset.unit.user.avoidedmuscle;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.user.avoidedmuscle.AvoidedMuscleReplaceRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.List;
import java.util.UUID;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class AvoidedMuscleReplaceRequestTest {

    private static final Validator VALIDATOR = Validation.byDefaultProvider()
            .configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory()
            .getValidator();

    @Nested
    class 기피_근육_교체_요청은_근육_목록을_담는다 {

        @Test
        void 유효하면_통과한다() {
            assertThat(VALIDATOR.validate(new AvoidedMuscleReplaceRequest(List.of(UUID.randomUUID())))).isEmpty();
        }

        @Test
        void 빈_목록도_통과한다() {
            // 전체 해제를 빈 배열로 표현하므로 비어 있는 것은 유효하다
            assertThat(VALIDATOR.validate(new AvoidedMuscleReplaceRequest(List.of()))).isEmpty();
        }

        @Test
        void 목록이_없으면_거른다() {
            assertThat(VALIDATOR.validate(new AvoidedMuscleReplaceRequest(null))).isNotEmpty();
        }
    }
}
