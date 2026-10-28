package com.fitset.core.domain.auth.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class AuthProviderTest {

    @Nested
    class 요청_provider_문자열을_변환할_수_있다 {

        @Test
        void kakao_google_apple은_해당_enum으로_변환된다() {
            assertThat(AuthProvider.from("kakao")).isEqualTo(AuthProvider.KAKAO);
            assertThat(AuthProvider.from("google")).isEqualTo(AuthProvider.GOOGLE);
            assertThat(AuthProvider.from("apple")).isEqualTo(AuthProvider.APPLE);
        }

        @Test
        void 대문자로_보내도_변환된다() {
            assertThat(AuthProvider.from("KAKAO")).isEqualTo(AuthProvider.KAKAO);
        }

        @Test
        void provider_가_없으면_AUTH_PROVIDER_UNSUPPORTED_예외() {
            assertThatThrownBy(() -> AuthProvider.from(null))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.AUTH_PROVIDER_UNSUPPORTED);
        }

        @Test
        void 지원하지_않는_provider면_AUTH_PROVIDER_UNSUPPORTED_예외() {
            assertThatThrownBy(() -> AuthProvider.from("naver"))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.AUTH_PROVIDER_UNSUPPORTED);
        }
    }
}
