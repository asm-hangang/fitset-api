package com.fitset.domain.auth.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;
import com.fitset.global.error.FitsetErrorResponseException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("인증 제공자")
class AuthProviderTest {

    @Nested
    @DisplayName("provider 문자열을 변환할 때")
    class From {

        @Test
        @DisplayName("kakao·google·apple 은 해당 enum 으로 변환된다")
        void convertsKakaoGoogleApple() {
            assertThat(AuthProvider.from("kakao")).isEqualTo(AuthProvider.KAKAO);
            assertThat(AuthProvider.from("google")).isEqualTo(AuthProvider.GOOGLE);
            assertThat(AuthProvider.from("apple")).isEqualTo(AuthProvider.APPLE);
        }

        @Test
        @DisplayName("대문자로 보내도 변환된다")
        void convertsUpperCase() {
            assertThat(AuthProvider.from("KAKAO")).isEqualTo(AuthProvider.KAKAO);
        }

        @Test
        @DisplayName("provider 가 없으면 AUTH_PROVIDER_UNSUPPORTED 예외가 발생한다")
        void unsupportedWhenNull() {
            assertThatThrownBy(() -> AuthProvider.from(null))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.AUTH_PROVIDER_UNSUPPORTED);
        }

        @Test
        @DisplayName("지원하지 않는 provider 면 AUTH_PROVIDER_UNSUPPORTED 예외가 발생한다")
        void unsupportedWhenUnknown() {
            assertThatThrownBy(() -> AuthProvider.from("naver"))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.AUTH_PROVIDER_UNSUPPORTED);
        }
    }
}
