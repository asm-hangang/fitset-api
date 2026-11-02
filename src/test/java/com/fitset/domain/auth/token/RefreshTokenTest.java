package com.fitset.domain.auth.token;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;
import com.fitset.global.error.FitsetErrorResponseException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("리프레시 토큰")
class RefreshTokenTest {

    private static RefreshToken token(Instant expiresAt) {
        return new RefreshToken(UUID.randomUUID(), "refresh-token-value", expiresAt);
    }

    @Nested
    @DisplayName("만료를 검증할 때")
    class VerifyNotExpired {

        @Test
        @DisplayName("만료 시각이 지났으면 AUTH_REFRESH_TOKEN_EXPIRED 예외가 발생한다")
        void expiredWhenPastExpiry() {
            // given
            Instant now = Instant.now();
            RefreshToken token = token(now.minus(1, ChronoUnit.SECONDS));

            // when & then
            assertThatThrownBy(() -> token.verifyNotExpired(now))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.AUTH_REFRESH_TOKEN_EXPIRED);
        }

        @Test
        @DisplayName("만료 시각 이전이면 예외 없이 통과한다")
        void passesBeforeExpiry() {
            // given
            Instant now = Instant.now();
            RefreshToken token = token(now.plus(1, ChronoUnit.DAYS));

            // when & then
            assertThatCode(() -> token.verifyNotExpired(now)).doesNotThrowAnyException();
        }
    }
}
