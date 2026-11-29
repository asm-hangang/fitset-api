package com.fitset.core.user.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("설정 수정 요청")
class UpdateUserSettingRequestTest {

    private static final Validator VALIDATOR = Validation.byDefaultProvider()
            .configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory()
            .getValidator();

    @Nested
    @DisplayName("필수 값을 검증할 때")
    class RequiredValues {

        @ParameterizedTest
        @ValueSource(ints = {0, 90, 600})
        @DisplayName("범위 안의 휴식 시간이면 통과한다")
        void passesWithRestInRange(int defaultRest) {
            assertThat(VALIDATOR.validate(new UpdateUserSettingRequest(true, true, true, true, defaultRest)))
                    .isEmpty();
        }

        @Test
        @DisplayName("빠진 값이 있으면 거른다")
        void rejectsMissingValue() {
            assertThat(VALIDATOR.validate(new UpdateUserSettingRequest(true, null, true, true, 90)))
                    .isNotEmpty();
        }
    }
}
