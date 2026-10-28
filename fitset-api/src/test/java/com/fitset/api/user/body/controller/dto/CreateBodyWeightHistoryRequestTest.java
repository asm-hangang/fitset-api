package com.fitset.api.user.body.controller.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.time.Instant;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CreateBodyWeightHistoryRequestTest {

    private static final Validator VALIDATOR = Validation.byDefaultProvider()
            .configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory()
            .getValidator();

    private static final Instant MEASURED_AT = Instant.parse("2026-07-25T07:30:00Z");

    @Nested
    class 체중_기록_요청은_체중과_측정_시각을_담는다 {

        @Test
        void 유효하면_통과한다() {
            assertThat(VALIDATOR.validate(
                    new CreateBodyWeightHistoryRequest(new BigDecimal("72.40"), MEASURED_AT))).isEmpty();
        }

        @Test
        void 측정_시각이_없으면_거른다() {
            assertThat(VALIDATOR.validate(
                    new CreateBodyWeightHistoryRequest(new BigDecimal("72.40"), null))).isNotEmpty();
        }
    }
}
