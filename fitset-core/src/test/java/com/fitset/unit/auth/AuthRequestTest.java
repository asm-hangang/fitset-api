package com.fitset.unit.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.auth.LoginRequest;
import com.fitset.auth.TokenRefreshRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * 존재·빈 값 규칙은 도메인이 아니라 요청 계약이 지킨다. 그 계약이 실제로 거르는지 확인한다.
 */
class AuthRequestTest {

    private static final Validator VALIDATOR = Validation.byDefaultProvider()
            .configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory()
            .getValidator();

    @Nested
    class 로그인_요청은_공급자와_토큰과_동의를_담는다 {

        @Test
        void 유효하면_통과한다() {
            assertThat(VALIDATOR.validate(new LoginRequest("kakao", "social-token", true))).isEmpty();
        }

        @Test
        void 공급자가_비면_거른다() {
            assertThat(VALIDATOR.validate(new LoginRequest(" ", "social-token", true))).isNotEmpty();
        }

        @Test
        void 공급자_토큰이_비면_거른다() {
            assertThat(VALIDATOR.validate(new LoginRequest("kakao", " ", true))).isNotEmpty();
        }

        @Test
        void 동의_여부가_없으면_거른다() {
            assertThat(VALIDATOR.validate(new LoginRequest("kakao", "social-token", null))).isNotEmpty();
        }

        @Test
        void 동의하지_않았어도_계약은_통과한다() {
            // 동의 여부는 값의 존재만 계약이 보고, 참이어야 한다는 규칙은 비즈니스 계층이 본다
            assertThat(VALIDATOR.validate(new LoginRequest("kakao", "social-token", false))).isEmpty();
        }
    }

    @Nested
    class 재발급_요청은_refresh_토큰을_담는다 {

        @Test
        void 유효하면_통과한다() {
            assertThat(VALIDATOR.validate(new TokenRefreshRequest("refresh-opaque"))).isEmpty();
        }

        @Test
        void 토큰이_비면_거른다() {
            assertThat(VALIDATOR.validate(new TokenRefreshRequest(" "))).isNotEmpty();
        }
    }
}
