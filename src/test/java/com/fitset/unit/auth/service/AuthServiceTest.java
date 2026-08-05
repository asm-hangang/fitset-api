package com.fitset.unit.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.SocialUser;
import com.fitset.auth.dto.LoginRequest;
import com.fitset.auth.dto.LoginResponse;
import com.fitset.auth.dto.TokenRefreshRequest;
import com.fitset.auth.oauth.OAuthTokenVerifier;
import com.fitset.auth.repository.RefreshTokenRepository;
import com.fitset.auth.service.AuthService;
import com.fitset.auth.token.JwtProvider;
import com.fitset.auth.token.RefreshTokenGenerator;
import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.user.dto.UserSummary;
import com.fitset.user.service.UserProfileService;
import com.fitset.user.service.UserService;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
    UserService userService;

    @Mock
    UserProfileService userProfileService;

    @Mock
    JwtProvider jwtProvider;

    @Mock
    RefreshTokenGenerator refreshTokenGenerator;

    @Mock
    RefreshTokenRepository refreshTokenRepository;

    AuthService authService;

    private AuthService authService() {
        return new AuthService(List.of(kakaoVerifier), userService, userProfileService, jwtProvider,
                refreshTokenGenerator, refreshTokenRepository);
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
            given(userService.findOrCreate("KAKAO", "kakao-123", "user@example.com"))
                    .willReturn(new UserSummary(userId, "KAKAO", "user@example.com", true));
            given(jwtProvider.createAccessToken(userId)).willReturn("access-jwt");
            given(jwtProvider.getAccessTokenTtlSeconds()).willReturn(900L);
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
    }

    @Nested
    class 사용자는_액세스_토큰을_재발급받을_수_있다 {

        @Test
        void 위조된_refresh_토큰이면_AUTH_REFRESH_TOKEN_INVALID_예외() {
            // given
            authService = authService();
            given(jwtProvider.parseUserId("bad-token"))
                    .willThrow(new BusinessException(ErrorCode.AUTH_TOKEN_INVALID));

            // when & then
            assertThatThrownBy(() -> authService.refresh(new TokenRefreshRequest("bad-token")))
                    .isInstanceOf(BusinessException.class);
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
