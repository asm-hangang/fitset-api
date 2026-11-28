package com.fitset.core.auth.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.fixture.auth.ConsentFixture;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * 존재·빈 값 규칙은 도메인이 아니라 요청 계약이 지킨다. 그 계약이 실제로 거르는지 확인한다.
 */
@DisplayName("인증 요청")
class AuthRequestTest {

    private static final Validator VALIDATOR = Validation.byDefaultProvider()
            .configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory()
            .getValidator();

    @Nested
    @DisplayName("로그인 요청을 검증할 때")
    class Login {

        @Test
        @DisplayName("유효하면 통과한다")
        void passesWhenValid() {
            assertThat(VALIDATOR.validate(new LoginRequest("kakao", "social-token", null, ConsentFixture.allAgreed())))
                    .isEmpty();
        }

        @Test
        @DisplayName("동의가 없어도 계약은 통과한다")
        void passesWithoutConsent() {
            // 처음 보는 계정이면 동의가 있어야 한다는 규칙은 비즈니스 계층이 본다
            assertThat(VALIDATOR.validate(new LoginRequest("kakao", "social-token", null, null)))
                    .isEmpty();
        }

        @Test
        @DisplayName("공급자가 비면 거른다")
        void rejectsBlankProvider() {
            assertThat(VALIDATOR.validate(new LoginRequest(" ", "social-token", null, null)))
                    .isNotEmpty();
        }

        @Test
        @DisplayName("공급자 토큰이 비면 거른다")
        void rejectsBlankProviderToken() {
            assertThat(VALIDATOR.validate(new LoginRequest("kakao", " ", null, null)))
                    .isNotEmpty();
        }

        @Test
        @DisplayName("동의 항목이 비면 거른다")
        void rejectsMissingConsentItem() {
            ConsentRequest consent = new ConsentRequest(ConsentFixture.VERSION, true, null, true, true);

            assertThat(VALIDATOR.validate(new LoginRequest("kakao", "social-token", null, consent)))
                    .isNotEmpty();
        }
    }

    @Nested
    @DisplayName("동의 요청을 검증할 때")
    class Consent {

        @Test
        @DisplayName("유효하면 통과한다")
        void passesWhenValid() {
            assertThat(VALIDATOR.validate(ConsentFixture.allAgreed())).isEmpty();
        }

        @Test
        @DisplayName("거부한 항목이 있어도 계약은 통과한다")
        void passesWithDeclinedItem() {
            // 필수 항목을 거부할 수 없다는 규칙은 비즈니스 계층이 본다
            assertThat(VALIDATOR.validate(ConsentFixture.withoutSensitiveHealth()))
                    .isEmpty();
        }

        @Test
        @DisplayName("버전이 비면 거른다")
        void rejectsBlankVersion() {
            assertThat(VALIDATOR.validate(new ConsentRequest(" ", true, true, true, true)))
                    .isNotEmpty();
        }

        @Test
        @DisplayName("항목 하나라도 없으면 거른다")
        void rejectsMissingItem() {
            assertThat(VALIDATOR.validate(new ConsentRequest(ConsentFixture.VERSION, true, true, true, null)))
                    .isNotEmpty();
        }
    }

    @Nested
    @DisplayName("재발급 요청을 검증할 때")
    class TokenRefresh {

        @Test
        @DisplayName("유효하면 통과한다")
        void passesWhenValid() {
            assertThat(VALIDATOR.validate(new TokenRefreshRequest("refresh-opaque")))
                    .isEmpty();
        }

        @Test
        @DisplayName("토큰이 비면 거른다")
        void rejectsBlankToken() {
            assertThat(VALIDATOR.validate(new TokenRefreshRequest(" "))).isNotEmpty();
        }
    }
}
