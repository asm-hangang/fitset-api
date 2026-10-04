package com.fitset.user.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class UpdateUserSettingRequestTest {

    private static final Validator VALIDATOR = Validation.byDefaultProvider()
            .configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory()
            .getValidator();

    @Nested
    class 설정_수정_요청은_모든_값과_0에서_600초_사이의_기본_휴식_시간을_담는다 {

        @ParameterizedTest
        @ValueSource(ints = {0, 90, 600})
        void 범위_안의_휴식_시간이면_통과한다(int defaultRest) {
            assertThat(VALIDATOR.validate(new UpdateUserSettingRequest(true, true, true, true, defaultRest, false))).isEmpty();
        }

        @ParameterizedTest
        @ValueSource(ints = {-1, 601})
        void 범위_밖의_휴식_시간이면_거른다(int defaultRest) {
            assertThat(VALIDATOR.validate(new UpdateUserSettingRequest(true, true, true, true, defaultRest, false))).isNotEmpty();
        }

        @Test
        void 빠진_값이_있으면_거른다() {
            assertThat(VALIDATOR.validate(new UpdateUserSettingRequest(true, null, true, true, 90, false))).isNotEmpty();
        }
    }
}
