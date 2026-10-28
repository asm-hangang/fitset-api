package com.fitset.api.auth.login.controller.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.api.auth.consent.controller.dto.ConsentRequest;
import com.fitset.api.fixture.auth.ConsentFixture;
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
    class 로그인_요청은_공급자와_토큰을_담고_동의는_선택이다 {

        @Test
        void 유효하면_통과한다() {
            assertThat(VALIDATOR.validate(new LoginRequest("kakao", "social-token", null, ConsentFixture.allAgreed())))
                    .isEmpty();
        }

        @Test
        void 동의가_없어도_계약은_통과한다() {
            // 처음 보는 계정이면 동의가 있어야 한다는 규칙은 비즈니스 계층이 본다
            assertThat(VALIDATOR.validate(new LoginRequest("kakao", "social-token", null, null))).isEmpty();
        }

        @Test
        void 공급자가_비면_거른다() {
            assertThat(VALIDATOR.validate(new LoginRequest(" ", "social-token", null, null))).isNotEmpty();
        }

        @Test
        void 공급자_토큰이_비면_거른다() {
            assertThat(VALIDATOR.validate(new LoginRequest("kakao", " ", null, null))).isNotEmpty();
        }

        @Test
        void 동의_항목이_비면_거른다() {
            ConsentRequest consent = new ConsentRequest(ConsentFixture.VERSION, true, null, true, true);

            assertThat(VALIDATOR.validate(new LoginRequest("kakao", "social-token", null, consent))).isNotEmpty();
        }
    }

    @Nested
    class 동의_요청은_버전과_항목별_동의_여부를_담는다 {

        @Test
        void 유효하면_통과한다() {
            assertThat(VALIDATOR.validate(ConsentFixture.allAgreed())).isEmpty();
        }

        @Test
        void 거부한_항목이_있어도_계약은_통과한다() {
            // 필수 항목을 거부할 수 없다는 규칙은 비즈니스 계층이 본다
            assertThat(VALIDATOR.validate(ConsentFixture.withoutSensitiveHealth())).isEmpty();
        }

        @Test
        void 버전이_비면_거른다() {
            assertThat(VALIDATOR.validate(new ConsentRequest(" ", true, true, true, true))).isNotEmpty();
        }

        @Test
        void 항목_하나라도_없으면_거른다() {
            assertThat(VALIDATOR.validate(new ConsentRequest(ConsentFixture.VERSION, true, true, true, null)))
                    .isNotEmpty();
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
