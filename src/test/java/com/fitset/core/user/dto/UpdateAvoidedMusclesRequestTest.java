package com.fitset.core.user.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.List;
import java.util.UUID;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("기피 근육 교체 요청")
class UpdateAvoidedMusclesRequestTest {

    private static final Validator VALIDATOR = Validation.byDefaultProvider()
            .configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory()
            .getValidator();

    @Nested
    @DisplayName("근육 목록을 검증할 때")
    class MuscleIds {

        @Test
        @DisplayName("유효하면 통과한다")
        void passesWhenValid() {
            assertThat(VALIDATOR.validate(new UpdateAvoidedMusclesRequest(List.of(UUID.randomUUID()))))
                    .isEmpty();
        }

        @Test
        @DisplayName("빈 목록도 통과한다")
        void passesWithEmptyList() {
            // 전체 해제를 빈 배열로 표현하므로 비어 있는 것은 유효하다
            assertThat(VALIDATOR.validate(new UpdateAvoidedMusclesRequest(List.of())))
                    .isEmpty();
        }

        @Test
        @DisplayName("목록이 없으면 거른다")
        void rejectsMissingList() {
            assertThat(VALIDATOR.validate(new UpdateAvoidedMusclesRequest(null)))
                    .isNotEmpty();
        }
    }
}
