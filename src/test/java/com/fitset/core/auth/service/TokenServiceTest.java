package com.fitset.core.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.auth.domain.AuthToken;
import com.fitset.core.auth.domain.RefreshToken;
import com.fitset.core.auth.dto.TokenRefreshRequest;
import com.fitset.core.auth.dto.TokenResponse;
import com.fitset.core.auth.repository.RefreshTokenRepository;
import com.fitset.global.event.UserLoggedOutEvent;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import com.fitset.global.security.token.JwtProvider;
import com.fitset.global.security.token.RefreshTokenGenerator;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
@DisplayName("토큰 서비스")
class TokenServiceTest {

    @Mock
    JwtProvider jwtProvider;

    @Mock
    RefreshTokenGenerator refreshTokenGenerator;

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    RefreshTokenRepository refreshTokenRepository;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @InjectMocks
    TokenService tokenService;

    private final UUID userId = UUID.randomUUID();

    @Nested
    @DisplayName("토큰을 발급할 때")
    class Issue {

        @Test
        @DisplayName("처음 발급이면 새로 저장한다")
        void savesNewWhenFirstIssue() {
            given(refreshTokenGenerator.generate()).willReturn("refresh-opaque");
            given(refreshTokenGenerator.expiresAt()).willReturn(Instant.now().plus(30, ChronoUnit.DAYS));
            given(jwtProvider.createAccessToken(userId)).willReturn("access-jwt");
            given(jwtProvider.getAccessTokenTtlSeconds()).willReturn(900L);
            given(refreshTokenRepository.findByUserId(userId)).willReturn(Optional.empty());

            AuthToken issued = tokenService.issue(userId);

            ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
            verify(refreshTokenRepository).save(captor.capture());
            assertThat(captor.getValue().getUserId()).isEqualTo(userId);
            assertThat(captor.getValue().getTokenValue()).isEqualTo("refresh-opaque");
            assertThat(issued.refreshToken()).isEqualTo("refresh-opaque");
            assertThat(issued.accessToken()).isEqualTo("access-jwt");
        }

        @Test
        @DisplayName("이미 있으면 저장하지 않고 회전한다")
        void rotatesWithoutSavingWhenExists() {
            RefreshToken existing =
                    new RefreshToken(userId, "old-refresh", Instant.now().plus(1, ChronoUnit.DAYS));
            given(refreshTokenGenerator.generate()).willReturn("refresh-opaque");
            given(refreshTokenGenerator.expiresAt()).willReturn(Instant.now().plus(30, ChronoUnit.DAYS));
            given(jwtProvider.createAccessToken(userId)).willReturn("access-jwt");
            given(jwtProvider.getAccessTokenTtlSeconds()).willReturn(900L);
            given(refreshTokenRepository.findByUserId(userId)).willReturn(Optional.of(existing));

            tokenService.issue(userId);

            assertThat(existing.getTokenValue()).isEqualTo("refresh-opaque");
            verify(refreshTokenRepository, never()).save(any(RefreshToken.class));
        }
    }

    @Nested
    @DisplayName("액세스 토큰을 재발급할 때")
    class Refresh {

        @Test
        @DisplayName("저장되지 않은 refresh 토큰이면 AUTH_REFRESH_TOKEN_INVALID 예외가 발생한다")
        void refreshTokenInvalidWhenNotStored() {
            given(refreshTokenRepository.findByTokenValue("bad-token")).willReturn(Optional.empty());

            assertThatThrownBy(() -> tokenService.refresh(new TokenRefreshRequest("bad-token")))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.AUTH_REFRESH_TOKEN_INVALID);
        }

        @Test
        @DisplayName("만료된 refresh 토큰이면 AUTH_REFRESH_TOKEN_EXPIRED 예외가 발생한다")
        void refreshTokenExpiredWhenExpired() {
            RefreshToken expired = new RefreshToken(
                    UUID.randomUUID(), "refresh-opaque", Instant.now().minus(1, ChronoUnit.DAYS));
            given(refreshTokenRepository.findByTokenValue("refresh-opaque")).willReturn(Optional.of(expired));

            assertThatThrownBy(() -> tokenService.refresh(new TokenRefreshRequest("refresh-opaque")))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.AUTH_REFRESH_TOKEN_EXPIRED);
        }

        @Test
        @DisplayName("유효하면 저장된 토큰을 새 값으로 교체하고 새 액세스 토큰과 함께 Bearer 로 돌려준다")
        void rotatesTokenAndReturnsBearer() {
            Instant newExpiresAt = Instant.now().plus(30, ChronoUnit.DAYS);
            RefreshToken stored =
                    new RefreshToken(userId, "old-refresh", Instant.now().plus(1, ChronoUnit.DAYS));
            given(refreshTokenRepository.findByTokenValue("old-refresh")).willReturn(Optional.of(stored));
            given(refreshTokenGenerator.generate()).willReturn("new-refresh");
            given(refreshTokenGenerator.expiresAt()).willReturn(newExpiresAt);
            given(jwtProvider.createAccessToken(userId)).willReturn("new-access-jwt");
            given(jwtProvider.getAccessTokenTtlSeconds()).willReturn(900L);

            TokenResponse response = tokenService.refresh(new TokenRefreshRequest("old-refresh"));

            assertThat(response.tokenType()).isEqualTo("Bearer");
            assertThat(response.accessToken()).isEqualTo("new-access-jwt");
            assertThat(response.refreshToken()).isEqualTo("new-refresh");
            assertThat(response.accessTokenExpiresIn()).isEqualTo(900L);
            assertThat(stored.getTokenValue()).isEqualTo("new-refresh");
            assertThat(stored.getExpiresAt()).isEqualTo(newExpiresAt);
        }
    }

    @Nested
    @DisplayName("로그아웃할 때")
    class Logout {

        @Test
        @DisplayName("로그아웃하면 refresh 토큰을 폐기하고 로그아웃 이벤트를 발행한다")
        void revokesRefreshTokenAndPublishesLoggedOutEvent() {
            tokenService.logout(userId);

            verify(refreshTokenRepository).deleteByUserId(userId);
            verify(eventPublisher).publishEvent(new UserLoggedOutEvent(userId));
        }
    }
}
