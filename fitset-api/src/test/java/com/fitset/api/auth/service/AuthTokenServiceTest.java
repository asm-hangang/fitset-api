package com.fitset.api.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;


import com.fitset.core.domain.auth.AuthToken;
import com.fitset.core.domain.auth.RefreshToken;
import com.fitset.core.domain.auth.repository.RefreshTokenRepository;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.infra.jwt.JwtProvider;
import com.fitset.core.infra.jwt.RefreshTokenGenerator;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthTokenServiceTest {

    @Mock
    RefreshTokenRepository refreshTokenRepository;

    @Mock
    RefreshTokenGenerator refreshTokenGenerator;

    @Mock
    JwtProvider jwtProvider;

    @InjectMocks
    AuthTokenService authTokenService;

    @BeforeEach
    void setUp() {
        given(refreshTokenGenerator.generate()).willReturn("refresh-opaque");
        given(refreshTokenGenerator.expiresAt()).willReturn(Instant.now().plus(30, ChronoUnit.DAYS));
        given(jwtProvider.createAccessToken(any())).willReturn("access-jwt");
        given(jwtProvider.getAccessTokenTtlSeconds()).willReturn(900L);
    }

    @Nested
    class 사용자당_refresh_토큰은_하나만_유지한다 {

        @Test
        void 처음_발급이면_새로_저장한다() {
            // given
            UUID userId = UUID.randomUUID();
            given(refreshTokenRepository.findByUserId(userId)).willReturn(Optional.empty());

            // when
            AuthToken issued = authTokenService.issue(userId);

            // then
            ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
            verify(refreshTokenRepository).save(captor.capture());
            assertThat(captor.getValue().getUserId()).isEqualTo(userId);
            assertThat(captor.getValue().getTokenValue()).isEqualTo("refresh-opaque");
            assertThat(issued.refreshToken()).isEqualTo("refresh-opaque");
            assertThat(issued.accessToken()).isEqualTo("access-jwt");
        }

        @Test
        void 이미_있으면_저장하지_않고_회전한다() {
            // given
            UUID userId = UUID.randomUUID();
            RefreshToken existing =
                    new RefreshToken(userId, "old-refresh", Instant.now().plus(1, ChronoUnit.DAYS));
            given(refreshTokenRepository.findByUserId(userId)).willReturn(Optional.of(existing));

            // when
            authTokenService.issue(userId);

            // then
            assertThat(existing.getTokenValue()).isEqualTo("refresh-opaque");
            verify(refreshTokenRepository, never()).save(any(RefreshToken.class));
        }
    }

    @Nested
    class 재발급은_저장된_토큰을_확인하고_회전시킨다 {

        @Test
        void 저장되지_않은_토큰이면_AUTH_REFRESH_TOKEN_INVALID_예외() {
            // given
            given(refreshTokenRepository.findByTokenValue("bad-token")).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> authTokenService.reissue("bad-token"))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.AUTH_REFRESH_TOKEN_INVALID);
        }

        @Test
        void 만료된_토큰이면_AUTH_REFRESH_TOKEN_EXPIRED_예외() {
            // given
            RefreshToken expired = new RefreshToken(
                    UUID.randomUUID(), "refresh-opaque", Instant.now().minus(1, ChronoUnit.DAYS));
            given(refreshTokenRepository.findByTokenValue("refresh-opaque")).willReturn(Optional.of(expired));

            // when & then
            assertThatThrownBy(() -> authTokenService.reissue("refresh-opaque"))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.AUTH_REFRESH_TOKEN_EXPIRED);
        }

        @Test
        void 유효하면_저장된_토큰이_새_값으로_교체되고_소유자를_알려준다() {
            // given
            UUID userId = UUID.randomUUID();
            Instant newExpiresAt = Instant.now().plus(30, ChronoUnit.DAYS);
            RefreshToken stored =
                    new RefreshToken(userId, "old-refresh", Instant.now().plus(1, ChronoUnit.DAYS));
            given(refreshTokenRepository.findByTokenValue("old-refresh")).willReturn(Optional.of(stored));
            given(refreshTokenGenerator.generate()).willReturn("new-refresh");
            given(refreshTokenGenerator.expiresAt()).willReturn(newExpiresAt);

            // when
            AuthToken rotated = authTokenService.reissue("old-refresh");

            // then
            assertThat(rotated.refreshToken()).isEqualTo("new-refresh");
            assertThat(rotated.accessTokenExpiresIn()).isEqualTo(900L);
            assertThat(stored.getTokenValue()).isEqualTo("new-refresh");
            assertThat(stored.getExpiresAt()).isEqualTo(newExpiresAt);
        }
    }

    @Nested
    class 로그아웃하면_토큰을_폐기한다 {

        @Test
        void 사용자의_토큰을_삭제한다() {
            // given
            UUID userId = UUID.randomUUID();

            // when
            authTokenService.revoke(userId);

            // then
            verify(refreshTokenRepository).deleteByUserId(userId);
        }
    }
}
