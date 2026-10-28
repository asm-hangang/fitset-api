package com.fitset.api.auth.login;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.fitset.core.domain.auth.token.RefreshToken;
import com.fitset.core.domain.auth.token.RefreshTokenRepository;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.infra.jwt.JwtProvider;
import com.fitset.core.infra.jwt.RefreshTokenGenerator;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RefreshTokenUseCaseTest {

    @Mock
    JwtProvider jwtProvider;

    @Mock
    RefreshTokenGenerator refreshTokenGenerator;

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    RefreshTokenRepository refreshTokenRepository;

    @InjectMocks
    RefreshTokenUseCase refreshTokenUseCase;

    @Nested
    class 사용자는_액세스_토큰을_재발급받을_수_있다 {

        @Test
        void 저장되지_않은_refresh_토큰이면_AUTH_REFRESH_TOKEN_INVALID_예외() {
            given(refreshTokenRepository.findByTokenValue("bad-token")).willReturn(Optional.empty());

            assertThatThrownBy(() -> refreshTokenUseCase.execute(new RefreshTokenUseCase.Input("bad-token")))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.AUTH_REFRESH_TOKEN_INVALID);
        }

        @Test
        void 만료된_refresh_토큰이면_AUTH_REFRESH_TOKEN_EXPIRED_예외() {
            RefreshToken expired = new RefreshToken(
                    UUID.randomUUID(), "refresh-opaque", Instant.now().minus(1, ChronoUnit.DAYS));
            given(refreshTokenRepository.findByTokenValue("refresh-opaque")).willReturn(Optional.of(expired));

            assertThatThrownBy(() -> refreshTokenUseCase.execute(new RefreshTokenUseCase.Input("refresh-opaque")))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.AUTH_REFRESH_TOKEN_EXPIRED);
        }

        @Test
        void 유효하면_저장된_토큰을_새_값으로_교체하고_새_액세스_토큰과_함께_Bearer_로_돌려준다() {
            UUID userId = UUID.randomUUID();
            Instant newExpiresAt = Instant.now().plus(30, ChronoUnit.DAYS);
            RefreshToken stored = new RefreshToken(userId, "old-refresh", Instant.now().plus(1, ChronoUnit.DAYS));
            given(refreshTokenRepository.findByTokenValue("old-refresh")).willReturn(Optional.of(stored));
            given(refreshTokenGenerator.generate()).willReturn("new-refresh");
            given(refreshTokenGenerator.expiresAt()).willReturn(newExpiresAt);
            given(jwtProvider.createAccessToken(userId)).willReturn("new-access-jwt");
            given(jwtProvider.getAccessTokenTtlSeconds()).willReturn(900L);

            RefreshTokenUseCase.Output output = refreshTokenUseCase.execute(new RefreshTokenUseCase.Input("old-refresh"));

            assertThat(output.tokenType()).isEqualTo("Bearer");
            assertThat(output.accessToken()).isEqualTo("new-access-jwt");
            assertThat(output.refreshToken()).isEqualTo("new-refresh");
            assertThat(output.accessTokenExpiresIn()).isEqualTo(900L);
            assertThat(stored.getTokenValue()).isEqualTo("new-refresh");
            assertThat(stored.getExpiresAt()).isEqualTo(newExpiresAt);
        }
    }
}
