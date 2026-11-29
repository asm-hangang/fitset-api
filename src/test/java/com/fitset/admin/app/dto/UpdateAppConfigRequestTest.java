package com.fitset.admin.app.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * 요청 계약은 값이 비었는지만 본다. 버전 표기·길이 규칙은 도메인이 지키며 AppConfigTest 가 덮는다.
 */
@DisplayName("앱 설정 변경 요청")
class UpdateAppConfigRequestTest {

    private static final Validator VALIDATOR = Validation.byDefaultProvider()
            .configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory()
            .getValidator();

    private static UpdateAppConfigRequest request(
            String androidMinVersion, String iosMinVersion, String updateMessage) {
        return new UpdateAppConfigRequest(androidMinVersion, iosMinVersion, null, null, updateMessage, "2026-10-23");
    }

    @Nested
    @DisplayName("필수 값을 검증할 때")
    class RequiredFields {

        @Test
        @DisplayName("다 채우면 통과한다")
        void passesWhenAllFilled() {
            assertThat(VALIDATOR.validate(request("1.2.0", "10.0.3", "업데이트해 주세요")))
                    .isEmpty();
        }

        @Test
        @DisplayName("버전이 비면 거른다")
        void rejectsMissingVersion() {
            assertThat(VALIDATOR.validate(request(null, "1.2.0", "업데이트해 주세요"))).isNotEmpty();
        }

        @Test
        @DisplayName("문구가 비면 거른다")
        void rejectsBlankMessage() {
            assertThat(VALIDATOR.validate(request("1.2.0", "1.2.0", " "))).isNotEmpty();
        }

        @Test
        @DisplayName("동의 화면 버전이 비면 거른다")
        void rejectsBlankConsentVersion() {
            UpdateAppConfigRequest request = new UpdateAppConfigRequest("1.2.0", "1.2.0", null, null, "업데이트해 주세요", " ");

            assertThat(VALIDATOR.validate(request)).isNotEmpty();
        }
    }
}
