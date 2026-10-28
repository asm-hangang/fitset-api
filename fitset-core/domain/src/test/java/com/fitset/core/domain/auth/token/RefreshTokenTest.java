package com.fitset.core.domain.auth.token;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class RefreshTokenTest {

    private static RefreshToken 토큰(Instant expiresAt) {
        return new RefreshToken(UUID.randomUUID(), "refresh-token-value", expiresAt);
    }

    @Nested
    class 만료를_검증한다 {

        @Test
        void 만료시각이_지났으면_AUTH_REFRESH_TOKEN_EXPIRED_예외() {
            // given
            Instant now = Instant.now();
            RefreshToken token = 토큰(now.minus(1, ChronoUnit.SECONDS));

            // when & then
            assertThatThrownBy(() -> token.verifyNotExpired(now))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.AUTH_REFRESH_TOKEN_EXPIRED);
        }

        @Test
        void 만료시각_이전이면_예외없이_통과한다() {
            // given
            Instant now = Instant.now();
            RefreshToken token = 토큰(now.plus(1, ChronoUnit.DAYS));

            // when & then
            assertThatCode(() -> token.verifyNotExpired(now)).doesNotThrowAnyException();
        }
    }
}
