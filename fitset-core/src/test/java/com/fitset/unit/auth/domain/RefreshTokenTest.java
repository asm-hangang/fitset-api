package com.fitset.unit.auth.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.auth.domain.RefreshToken;
import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class RefreshTokenTest {

    @Nested
    class 리프레시_토큰을_발급하고_회전할_수_있다 {

        @Test
        void 발급하면_사용자와_토큰값_만료가_설정된다() {
            // given
            UUID userId = UUID.randomUUID();
            Instant expiresAt = Instant.now().plus(30, ChronoUnit.DAYS);

            // when
            RefreshToken token = RefreshToken.issue(userId, "refresh-token-value", expiresAt);

            // then
            assertThat(token.getUserId()).isEqualTo(userId);
            assertThat(token.getTokenValue()).isEqualTo("refresh-token-value");
            assertThat(token.getExpiresAt()).isEqualTo(expiresAt);
        }

        @Test
        void 회전하면_토큰값과_만료가_교체된다() {
            // given
            RefreshToken token = RefreshToken.issue(
                    UUID.randomUUID(), "old-value", Instant.now().plus(1, ChronoUnit.DAYS));
            Instant newExpiresAt = Instant.now().plus(30, ChronoUnit.DAYS);

            // when
            token.rotate("new-value", newExpiresAt);

            // then
            assertThat(token.getTokenValue()).isEqualTo("new-value");
            assertThat(token.getExpiresAt()).isEqualTo(newExpiresAt);
        }
    }

    @Nested
    class 만료를_검증한다 {

        @Test
        void 만료시각이_지났으면_AUTH_REFRESH_TOKEN_EXPIRED_예외() {
            // given
            Instant now = Instant.now();
            RefreshToken token = RefreshToken.issue(
                    UUID.randomUUID(), "value", now.minus(1, ChronoUnit.SECONDS));

            // when & then
            assertThatThrownBy(() -> token.validateNotExpired(now))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.AUTH_REFRESH_TOKEN_EXPIRED);
        }

        @Test
        void 만료시각_이전이면_예외없이_통과한다() {
            // given
            Instant now = Instant.now();
            RefreshToken token = RefreshToken.issue(
                    UUID.randomUUID(), "value", now.plus(1, ChronoUnit.DAYS));

            // when & then
            assertThatCode(() -> token.validateNotExpired(now)).doesNotThrowAnyException();
        }
    }
}
