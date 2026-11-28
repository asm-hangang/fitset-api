package com.fitset.core.user.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.time.Instant;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("체중 기록 생성 요청")
class CreateBodyWeightHistoryRequestTest {

    private static final Validator VALIDATOR = Validation.byDefaultProvider()
            .configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory()
            .getValidator();

    private static final Instant MEASURED_AT = Instant.parse("2026-07-25T07:30:00Z");

    @Nested
    @DisplayName("체중과 측정 시각을 검증할 때")
    class WeightAndMeasuredAt {

        @Test
        @DisplayName("유효하면 통과한다")
        void passesWhenValid() {
            assertThat(VALIDATOR.validate(
                    new CreateBodyWeightHistoryRequest(new BigDecimal("72.40"), MEASURED_AT))).isEmpty();
        }

        @Test
        @DisplayName("측정 시각이 없으면 거른다")
        void rejectsMissingMeasuredAt() {
            assertThat(VALIDATOR.validate(
                    new CreateBodyWeightHistoryRequest(new BigDecimal("72.40"), null))).isNotEmpty();
        }
    }
}
