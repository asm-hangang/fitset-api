package com.fitset.admin.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * 버전 표기·길이 규칙은 요청 계약이 지킨다. 그 계약이 실제로 거르는지 확인한다.
 */
class UpdateAppConfigRequestTest {

    private static final Validator VALIDATOR = Validation.byDefaultProvider()
            .configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory()
            .getValidator();

    private static UpdateAppConfigRequest 요청(String androidMinVersion, String iosMinVersion, String updateMessage) {
        return new UpdateAppConfigRequest(androidMinVersion, iosMinVersion, null, null, updateMessage);
    }

    @Nested
    class 최소_버전은_major_minor_patch_로_적는다 {

        @Test
        void 세_자리_숫자면_통과한다() {
            assertThat(VALIDATOR.validate(요청("1.2.0", "10.0.3", "업데이트해 주세요"))).isEmpty();
        }

        @Test
        void 두_자리거나_글자가_섞이면_거른다() {
            assertThat(VALIDATOR.validate(요청("1.2", "1.2.0", "업데이트해 주세요"))).isNotEmpty();
            assertThat(VALIDATOR.validate(요청("1.2.0", "v1.2.0", "업데이트해 주세요"))).isNotEmpty();
        }

        @Test
        void 비면_거른다() {
            assertThat(VALIDATOR.validate(요청(null, "1.2.0", "업데이트해 주세요"))).isNotEmpty();
        }
    }

    @Nested
    class 안내_문구는_비울_수_없고_200자_이하다 {

        @Test
        void 비면_거른다() {
            assertThat(VALIDATOR.validate(요청("1.2.0", "1.2.0", " "))).isNotEmpty();
        }

        @Test
        void 이백자를_넘으면_거른다() {
            assertThat(VALIDATOR.validate(요청("1.2.0", "1.2.0", "가".repeat(201)))).isNotEmpty();
        }
    }
}
