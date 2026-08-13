package com.fitset.unit.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.fitset.auth.AuthProvider;
import com.fitset.auth.AuthService;
import com.fitset.auth.LoginRequest;
import com.fitset.auth.LoginResponse;
import com.fitset.auth.OAuthTokenVerifier;
import com.fitset.auth.RefreshTokenManager;
import com.fitset.auth.SocialUser;
import com.fitset.auth.TokenRefreshRequest;
import com.fitset.auth.TokenResponse;
import com.fitset.auth.AccessTokenProvider;
import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.user.User;
import com.fitset.user.UserReader;
import com.fitset.user.UserWriter;
import com.fitset.user.profile.UserProfileReader;
import java.util.List;
import java.util.Optional;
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
    UserReader userReader;

    @Mock
    UserWriter userWriter;

    @Mock
    UserProfileReader userProfileReader;

    @Mock
    AccessTokenProvider accessTokenProvider;

    @Mock
    RefreshTokenManager refreshTokenManager;

    AuthService authService;

    private AuthService authService() {
        return new AuthService(List.of(kakaoVerifier), userReader, userWriter, userProfileReader,
                accessTokenProvider, refreshTokenManager);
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
        void 처음_보는_소셜_계정이면_가입시키고_신규로_표시한다() {
            // given
            authService = authService();
            UUID userId = UUID.randomUUID();
            소셜_검증_통과();
            User user = 사용자(userId);
            given(userReader.findBySocialAccount("KAKAO", "kakao-123")).willReturn(Optional.empty());
            given(userWriter.append(any(User.class))).willReturn(user);
            토큰_발급_스텁(userId, "access-jwt", "refresh-opaque");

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
        void 이미_가입한_계정이면_신규로_표시하지_않는다() {
            // given
            authService = authService();
            UUID userId = UUID.randomUUID();
            소셜_검증_통과();
            User user = 사용자(userId);
            given(userReader.findBySocialAccount("KAKAO", "kakao-123")).willReturn(Optional.of(user));
            토큰_발급_스텁(userId, "access-jwt", "refresh-opaque");

            // when
            LoginResponse response = authService.login(new LoginRequest("kakao", "token", true));

            // then
            assertThat(response.isNewUser()).isFalse();
        }

        @Test
        void 프로필_보유_여부를_함께_알려준다() {
            // given
            authService = authService();
            UUID userId = UUID.randomUUID();
            소셜_검증_통과();
            User user = 사용자(userId);
            given(userReader.findBySocialAccount("KAKAO", "kakao-123")).willReturn(Optional.of(user));
            토큰_발급_스텁(userId, "access-jwt", "refresh-opaque");
            given(userProfileReader.exists(userId)).willReturn(true);

            // when & then
            assertThat(authService.login(new LoginRequest("kakao", "token", true)).hasProfile()).isTrue();
        }

        private void 소셜_검증_통과() {
            given(kakaoVerifier.supports(AuthProvider.KAKAO)).willReturn(true);
            given(kakaoVerifier.verify("token")).willReturn(new SocialUser("kakao-123", "user@example.com"));
        }

        private void 토큰_발급_스텁(UUID userId, String accessToken, String refreshToken) {
            given(accessTokenProvider.createAccessToken(userId)).willReturn(accessToken);
            given(accessTokenProvider.getAccessTokenTtlSeconds()).willReturn(900L);
            given(refreshTokenManager.issue(userId)).willReturn(refreshToken);
        }
    }

    @Nested
    class 사용자는_액세스_토큰을_재발급받을_수_있다 {

        @Test
        void 저장되지_않은_refresh_토큰이면_AUTH_REFRESH_TOKEN_INVALID_예외() {
            // given
            authService = authService();
            willThrow(new BusinessException(ErrorCode.AUTH_REFRESH_TOKEN_INVALID))
                    .given(refreshTokenManager).rotate("bad-token");

            // when & then
            assertThatThrownBy(() -> authService.refresh(new TokenRefreshRequest("bad-token")))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.AUTH_REFRESH_TOKEN_INVALID);
        }

        @Test
        void 유효하면_새_액세스_토큰과_회전된_refresh_토큰을_반환한다() {
            // given
            authService = authService();
            UUID userId = UUID.randomUUID();
            given(refreshTokenManager.rotate("old-refresh"))
                    .willReturn(new RefreshTokenManager.RotatedToken(userId, "new-refresh"));
            given(accessTokenProvider.createAccessToken(userId)).willReturn("new-access-jwt");
            given(accessTokenProvider.getAccessTokenTtlSeconds()).willReturn(900L);

            // when
            TokenResponse response = authService.refresh(new TokenRefreshRequest("old-refresh"));

            // then
            assertThat(response.accessToken()).isEqualTo("new-access-jwt");
            assertThat(response.refreshToken()).isEqualTo("new-refresh");
            assertThat(response.tokenType()).isEqualTo("Bearer");
            assertThat(response.accessTokenExpiresIn()).isEqualTo(900L);
        }
    }

    @Nested
    class 사용자는_로그아웃할_수_있다 {

        @Test
        void 로그아웃하면_사용자의_refresh_토큰을_폐기한다() {
            // given
            authService = authService();
            UUID userId = UUID.randomUUID();

            // when
            authService.logout(userId);

            // then
            verify(refreshTokenManager).revoke(userId);
        }
    }
}
