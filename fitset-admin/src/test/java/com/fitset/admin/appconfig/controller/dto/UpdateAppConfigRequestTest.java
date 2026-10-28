package com.fitset.admin.appconfig.controller.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * 요청 계약은 값이 비었는지만 본다. 버전 표기·길이 규칙은 도메인이 지키며 AppConfigTest 가 덮는다.
 */
class UpdateAppConfigRequestTest {

    private static final Validator VALIDATOR = Validation.byDefaultProvider()
            .configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory()
            .getValidator();

    private static UpdateAppConfigRequest 요청(String androidMinVersion, String iosMinVersion, String updateMessage) {
        return new UpdateAppConfigRequest(androidMinVersion, iosMinVersion, null, null, updateMessage, "2026-10-23");
    }

    @Nested
    class 최소_버전과_안내_문구와_동의_화면_버전은_비울_수_없다 {

        @Test
        void 다_채우면_통과한다() {
            assertThat(VALIDATOR.validate(요청("1.2.0", "10.0.3", "업데이트해 주세요"))).isEmpty();
        }

        @Test
        void 버전이_비면_거른다() {
            assertThat(VALIDATOR.validate(요청(null, "1.2.0", "업데이트해 주세요"))).isNotEmpty();
        }

        @Test
        void 문구가_비면_거른다() {
            assertThat(VALIDATOR.validate(요청("1.2.0", "1.2.0", " "))).isNotEmpty();
        }

        @Test
        void 동의_화면_버전이_비면_거른다() {
            UpdateAppConfigRequest request = new UpdateAppConfigRequest("1.2.0", "1.2.0", null, null, "업데이트해 주세요", " ");

            assertThat(VALIDATOR.validate(request)).isNotEmpty();
        }
    }
}
