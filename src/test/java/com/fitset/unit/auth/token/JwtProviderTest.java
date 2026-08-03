package com.fitset.unit.auth.token;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.auth.token.JwtProperties;
import com.fitset.auth.token.JwtProvider;
import com.fitset.auth.token.RsaKeyProvider;
import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class JwtProviderTest {

    private static final JwtProperties PROPERTIES = new JwtProperties(
            null, null, Duration.ofMinutes(15), Duration.ofDays(30));

    private final JwtProvider jwtProvider = new JwtProvider(new RsaKeyProvider(PROPERTIES), PROPERTIES);

    @Nested
    class 토큰을_발급하고_사용자_식별자를_복원할_수_있다 {

        @Test
        void access_토큰을_파싱하면_원래_사용자_식별자가_나온다() {
            // given
            UUID userId = UUID.randomUUID();

            // when
            String accessToken = jwtProvider.createAccessToken(userId);

            // then
            assertThat(jwtProvider.parseUserId(accessToken)).isEqualTo(userId);
        }

        @Test
        void refresh_토큰을_파싱하면_원래_사용자_식별자가_나온다() {
            // given
            UUID userId = UUID.randomUUID();

            // when
            String refreshToken = jwtProvider.createRefreshToken(userId);

            // then
            assertThat(jwtProvider.parseUserId(refreshToken)).isEqualTo(userId);
        }

        @Test
        void 위조된_토큰이면_AUTH_TOKEN_INVALID_예외() {
            // when & then
            assertThatThrownBy(() -> jwtProvider.parseUserId("not-a-valid-jwt"))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.AUTH_TOKEN_INVALID);
        }
    }

    @Nested
    class access_만료를_초로_제공한다 {

        @Test
        void 설정된_만료가_초로_반환된다() {
            assertThat(jwtProvider.getAccessTokenTtlSeconds()).isEqualTo(900L);
        }
    }
}
