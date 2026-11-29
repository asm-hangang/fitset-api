package com.fitset.global.security.token;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import io.jsonwebtoken.JwtException;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

@DisplayName("JwtProvider")
class JwtProviderTest {

    private static final TokenProperties PROPERTIES =
            new TokenProperties(null, null, Duration.ofMinutes(15), Duration.ofDays(30));

    private final JwtProvider jwtProvider =
            new JwtProvider(new RsaKeyProvider(PROPERTIES, new MockEnvironment()), PROPERTIES);

    @Nested
    @DisplayName("토큰을 발급하고 파싱할 때")
    class IssueAndParse {

        @Test
        @DisplayName("access 토큰을 파싱하면 원래 사용자 식별자가 나온다")
        void parsesUserIdFromAccessToken() {
            // given
            UUID userId = UUID.randomUUID();

            // when
            String accessToken = jwtProvider.createAccessToken(userId);

            // then
            assertThat(jwtProvider.parseUserId(accessToken)).isEqualTo(userId);
        }

        @Test
        @DisplayName("위조된 토큰이면 AUTH_TOKEN_INVALID 예외가 발생한다")
        void tokenInvalidWhenForged() {
            // when & then
            assertThatThrownBy(() -> jwtProvider.parseUserId("not-a-valid-jwt"))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.AUTH_TOKEN_INVALID);
        }

        @Test
        @DisplayName("위조된 토큰이면 파싱 실패 원인을 예외에 담는다")
        void wrapsParseFailureCauseWhenForged() {
            // when & then
            assertThatThrownBy(() -> jwtProvider.parseUserId("not-a-valid-jwt"))
                    .isInstanceOf(FitsetClientErrorException.class)
                    .hasCauseInstanceOf(JwtException.class);
        }
    }

    @Nested
    @DisplayName("관리자 토큰과 사용자 토큰을 구분할 때")
    class AdminAndUserToken {

        @Test
        @DisplayName("관리자 토큰을 파싱하면 원래 관리자 식별자가 나온다")
        void parsesAdminIdFromAdminToken() {
            // given
            UUID adminId = UUID.randomUUID();

            // when
            String accessToken = jwtProvider.createAdminAccessToken(adminId);

            // then
            assertThat(jwtProvider.parseAdminId(accessToken)).isEqualTo(adminId);
        }

        @Test
        @DisplayName("관리자 토큰을 사용자 토큰으로 읽으면 AUTH_TOKEN_INVALID 예외가 발생한다")
        void tokenInvalidWhenAdminTokenReadAsUser() {
            // given
            String adminToken = jwtProvider.createAdminAccessToken(UUID.randomUUID());

            // when & then
            assertThatThrownBy(() -> jwtProvider.parseUserId(adminToken))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.AUTH_TOKEN_INVALID);
        }

        @Test
        @DisplayName("사용자 토큰을 관리자 토큰으로 읽으면 AUTH_TOKEN_INVALID 예외가 발생한다")
        void tokenInvalidWhenUserTokenReadAsAdmin() {
            // given
            String userToken = jwtProvider.createAccessToken(UUID.randomUUID());

            // when & then
            assertThatThrownBy(() -> jwtProvider.parseAdminId(userToken))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.AUTH_TOKEN_INVALID);
        }
    }

    @Nested
    @DisplayName("access 만료를 초로 제공할 때")
    class AccessExpiresIn {

        @Test
        @DisplayName("설정된 만료가 초로 반환된다")
        void returnsConfiguredExpiryInSeconds() {
            assertThat(jwtProvider.getAccessTokenTtlSeconds()).isEqualTo(900L);
        }
    }
}
