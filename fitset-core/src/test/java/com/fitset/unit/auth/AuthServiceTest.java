package com.fitset.unit.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.auth.AuthProvider;
import com.fitset.auth.RefreshToken;
import com.fitset.auth.SocialUser;
import com.fitset.auth.LoginRequest;
import com.fitset.auth.LoginResponse;
import com.fitset.auth.TokenRefreshRequest;
import com.fitset.auth.TokenResponse;
import com.fitset.auth.OAuthTokenVerifier;
import com.fitset.auth.RefreshTokenRepository;
import com.fitset.auth.AuthService;
import com.fitset.auth.AccessTokenProvider;
import com.fitset.auth.RefreshTokenGenerator;
import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.user.User;
import com.fitset.user.profile.UserProfileRepository;
import com.fitset.user.UserRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {

    @Mock
    OAuthTokenVerifier kakaoVerifier;

    @Mock
    UserRepository userRepository;

    @Mock
    UserProfileRepository userProfileRepository;

    @Mock
    AccessTokenProvider accessTokenProvider;

    @Mock
    RefreshTokenGenerator refreshTokenGenerator;

    @Mock
    RefreshTokenRepository refreshTokenRepository;

    AuthService authService;

    private AuthService authService() {
        return new AuthService(List.of(kakaoVerifier), userRepository, userProfileRepository, accessTokenProvider,
                refreshTokenGenerator, refreshTokenRepository);
    }

    private static User 사용자(UUID id) {
        User user = mock(User.class);
        given(user.getId()).willReturn(id);
        given(user.getProvider()).willReturn("KAKAO");
        given(user.getEmail()).willReturn("user@example.com");
        return user;
    }

    @Nested
    class 사용자는_소셜_로그인을_할_수_있다 {

        @Test
        void 지원하지_않는_provider면_AUTH_PROVIDER_UNSUPPORTED_예외() {
            // given
            authService = authService();
            LoginRequest request = new LoginRequest("apple", "token", true);

            // when & then
            assertThatThrownBy(() -> authService.login(request))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.AUTH_PROVIDER_UNSUPPORTED);
        }

        @Test
        void 개인정보_미동의면_PRIVACY_CONSENT_REQUIRED_예외() {
            // given
            authService = authService();
            LoginRequest request = new LoginRequest("kakao", "token", false);

            // when & then
            assertThatThrownBy(() -> authService.login(request))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.PRIVACY_CONSENT_REQUIRED);
        }

        @Test
        void 검증에_성공하면_토큰과_사용자_요약을_반환한다() {
            // given
            authService = authService();
            UUID userId = UUID.randomUUID();
            given(kakaoVerifier.supports(AuthProvider.KAKAO)).willReturn(true);
            given(kakaoVerifier.verify("token")).willReturn(new SocialUser("kakao-123", "user@example.com"));
            User user = 사용자(userId);
            given(userRepository.findByProviderAndProviderUserId("KAKAO", "kakao-123"))
                    .willReturn(Optional.empty());
            given(userRepository.save(any(User.class))).willReturn(user);
            given(accessTokenProvider.createAccessToken(userId)).willReturn("access-jwt");
            given(accessTokenProvider.getAccessTokenTtlSeconds()).willReturn(900L);
            given(refreshTokenGenerator.generate()).willReturn("refresh-opaque");
            given(refreshTokenGenerator.expiresAt()).willReturn(Instant.now().plus(30, ChronoUnit.DAYS));

            // when
            LoginResponse response = authService.login(new LoginRequest("kakao", "token", true));

            // then
            assertThat(response.accessToken()).isEqualTo("access-jwt");
            assertThat(response.refreshToken()).isEqualTo("refresh-opaque");
            assertThat(response.tokenType()).isEqualTo("Bearer");
            assertThat(response.accessTokenExpiresIn()).isEqualTo(900L);
            assertThat(response.isNewUser()).isTrue();
            assertThat(response.user().id()).isEqualTo(userId);
        }

        @Test
        void 첫_로그인이면_refresh_토큰을_새로_저장한다() {
            // given
            authService = authService();
            UUID userId = UUID.randomUUID();
            로그인_검증_통과(userId);
            given(refreshTokenRepository.findByUserId(userId)).willReturn(Optional.empty());

            // when
            authService.login(new LoginRequest("kakao", "token", true));

            // then
            ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
            verify(refreshTokenRepository).save(captor.capture());
            assertThat(captor.getValue().getUserId()).isEqualTo(userId);
            assertThat(captor.getValue().getTokenValue()).isEqualTo("refresh-opaque");
        }

        @Test
        void 재로그인이면_새로_저장하지_않고_기존_토큰을_회전한다() {
            // given
            authService = authService();
            UUID userId = UUID.randomUUID();
            로그인_검증_통과(userId);
            RefreshToken existing = RefreshToken.issue(userId, "old-refresh", Instant.now().plus(1, ChronoUnit.DAYS));
            given(refreshTokenRepository.findByUserId(userId)).willReturn(Optional.of(existing));

            // when
            authService.login(new LoginRequest("kakao", "token", true));

            // then
            assertThat(existing.getTokenValue()).isEqualTo("refresh-opaque");
            verify(refreshTokenRepository, never()).save(any(RefreshToken.class));
        }

        private void 로그인_검증_통과(UUID userId) {
            given(kakaoVerifier.supports(AuthProvider.KAKAO)).willReturn(true);
            given(kakaoVerifier.verify("token")).willReturn(new SocialUser("kakao-123", "user@example.com"));
            User user = 사용자(userId);
            given(userRepository.findByProviderAndProviderUserId("KAKAO", "kakao-123"))
                    .willReturn(Optional.of(user));
            given(refreshTokenGenerator.generate()).willReturn("refresh-opaque");
            given(refreshTokenGenerator.expiresAt()).willReturn(Instant.now().plus(30, ChronoUnit.DAYS));
        }
    }

    @Nested
    class 사용자는_액세스_토큰을_재발급받을_수_있다 {

        @Test
        void 저장되지_않은_refresh_토큰이면_AUTH_REFRESH_TOKEN_INVALID_예외() {
            // given
            authService = authService();
            given(refreshTokenRepository.findByTokenValue("bad-token")).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> authService.refresh(new TokenRefreshRequest("bad-token")))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.AUTH_REFRESH_TOKEN_INVALID);
        }

        @Test
        void 만료된_refresh_토큰이면_AUTH_REFRESH_TOKEN_EXPIRED_예외() {
            // given
            authService = authService();
            RefreshToken expired = RefreshToken.issue(
                    UUID.randomUUID(), "refresh-opaque", Instant.now().minus(1, ChronoUnit.DAYS));
            given(refreshTokenRepository.findByTokenValue("refresh-opaque")).willReturn(Optional.of(expired));

            // when & then
            assertThatThrownBy(() -> authService.refresh(new TokenRefreshRequest("refresh-opaque")))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.AUTH_REFRESH_TOKEN_EXPIRED);
        }

        @Test
        void 유효하면_새_액세스_토큰과_회전된_refresh_토큰을_반환한다() {
            // given
            authService = authService();
            UUID userId = UUID.randomUUID();
            Instant newExpiresAt = Instant.now().plus(30, ChronoUnit.DAYS);
            RefreshToken stored = RefreshToken.issue(userId, "old-refresh", Instant.now().plus(1, ChronoUnit.DAYS));
            given(refreshTokenRepository.findByTokenValue("old-refresh")).willReturn(Optional.of(stored));
            given(accessTokenProvider.createAccessToken(userId)).willReturn("new-access-jwt");
            given(accessTokenProvider.getAccessTokenTtlSeconds()).willReturn(900L);
            given(refreshTokenGenerator.generate()).willReturn("new-refresh");
            given(refreshTokenGenerator.expiresAt()).willReturn(newExpiresAt);

            // when
            TokenResponse response = authService.refresh(new TokenRefreshRequest("old-refresh"));

            // then
            assertThat(response.accessToken()).isEqualTo("new-access-jwt");
            assertThat(response.refreshToken()).isEqualTo("new-refresh");
            assertThat(response.tokenType()).isEqualTo("Bearer");
            assertThat(response.accessTokenExpiresIn()).isEqualTo(900L);
        }

        @Test
        void 재발급하면_저장된_토큰이_새_값으로_교체된다() {
            // given
            authService = authService();
            UUID userId = UUID.randomUUID();
            Instant newExpiresAt = Instant.now().plus(30, ChronoUnit.DAYS);
            RefreshToken stored = RefreshToken.issue(userId, "old-refresh", Instant.now().plus(1, ChronoUnit.DAYS));
            given(refreshTokenRepository.findByTokenValue("old-refresh")).willReturn(Optional.of(stored));
            given(refreshTokenGenerator.generate()).willReturn("new-refresh");
            given(refreshTokenGenerator.expiresAt()).willReturn(newExpiresAt);

            // when
            authService.refresh(new TokenRefreshRequest("old-refresh"));

            // then
            assertThat(stored.getTokenValue()).isEqualTo("new-refresh");
            assertThat(stored.getExpiresAt()).isEqualTo(newExpiresAt);
        }
    }

    @Nested
    class 사용자는_로그아웃할_수_있다 {

        @Test
        void 로그아웃하면_사용자의_refresh_토큰을_삭제한다() {
            // given
            authService = authService();
            UUID userId = UUID.randomUUID();

            // when
            authService.logout(userId);

            // then
            verify(refreshTokenRepository).deleteByUserId(userId);
        }
    }
}
