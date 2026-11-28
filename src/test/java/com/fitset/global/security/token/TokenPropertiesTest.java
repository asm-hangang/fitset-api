package com.fitset.global.security.token;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.global.exception.FitsetInitializationException;
import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("토큰 설정값")
class TokenPropertiesTest {

    private static final Duration ACCESS_TTL = Duration.ofMinutes(15);
    private static final Duration REFRESH_TTL = Duration.ofDays(30);

    @Nested
    @DisplayName("토큰 만료 기간을 검증할 때")
    class Validation {

        @Test
        @DisplayName("액세스 토큰 만료 기간이 없으면 예외가 발생한다")
        void throwsWhenAccessTtlMissing() {
            assertThatThrownBy(() -> new TokenProperties(null, null, null, REFRESH_TTL))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("액세스 토큰 만료 기간이 입력되지 않았습니다");
        }

        @Test
        @DisplayName("액세스 토큰 만료 기간이 양수가 아니면 예외가 발생한다")
        void throwsWhenAccessTtlNotPositive() {
            assertThatThrownBy(() -> new TokenProperties(null, null, Duration.ZERO, REFRESH_TTL))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("액세스 토큰 만료 기간은 양수여야 합니다");
        }

        @Test
        @DisplayName("리프레시 토큰 만료 기간이 없으면 예외가 발생한다")
        void throwsWhenRefreshTtlMissing() {
            assertThatThrownBy(() -> new TokenProperties(null, null, ACCESS_TTL, null))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("리프레시 토큰 만료 기간이 입력되지 않았습니다");
        }

        @Test
        @DisplayName("리프레시 토큰 만료 기간이 양수가 아니면 예외가 발생한다")
        void throwsWhenRefreshTtlNotPositive() {
            assertThatThrownBy(() -> new TokenProperties(null, null, ACCESS_TTL, Duration.ofDays(-1)))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("리프레시 토큰 만료 기간은 양수여야 합니다");
        }
    }

    @Nested
    @DisplayName("개인키를 주입하지 않을 때")
    class OptionalPrivateKey {

        // 로컬·테스트는 미주입 시 RsaKeyProvider 가 기동 시 키페어를 만든다.
        @Test
        @DisplayName("개인키와 keyId 가 없어도 기동한다")
        void startsWithoutPrivateKeyAndKeyId() {
            assertThatCode(() -> new TokenProperties(null, null, ACCESS_TTL, REFRESH_TTL))
                    .doesNotThrowAnyException();
        }
    }
}
