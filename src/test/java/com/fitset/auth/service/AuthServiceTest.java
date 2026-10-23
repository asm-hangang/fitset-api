package com.fitset.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;

import com.fitset.auth.component.AuthTokenManager;
import com.fitset.auth.component.SocialIdentityVerifier;
import com.fitset.auth.component.UserRegistrar;
import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.ConsentProperties;
import com.fitset.auth.domain.RegisteredUser;
import com.fitset.auth.domain.SocialUser;
import com.fitset.auth.dto.LoginRequest;
import com.fitset.auth.domain.LoginResult;
import com.fitset.auth.dto.TokenRefreshRequest;
import com.fitset.auth.domain.SocialIdentity;
import com.fitset.auth.domain.AuthToken;
import com.fitset.auth.repository.UserConsentRepository;
import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.custom.FitsetErrorResponseException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.fixture.auth.ConsentFixture;
import com.fitset.notification.repository.PushTokenRepository;
import com.fitset.user.repository.UserProfileRepository;

import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {

    @Mock
    SocialIdentityVerifier socialIdentityVerifier;

    @Mock
    UserRegistrar userRegistrar;

    @Mock
    UserProfileRepository userProfileRepository;

    @Mock
    AuthTokenManager authTokenManager;

    @Mock
    PushTokenRepository pushTokenRepository;

    @Mock
    UserConsentRepository userConsentRepository;

    AuthService authService;

    private AuthService authService() {
        return new AuthService(
                socialIdentityVerifier, userRegistrar, userProfileRepository, authTokenManager, pushTokenRepository,
                userConsentRepository, new ConsentProperties(ConsentFixture.VERSION));
    }

    private static SocialUser 사용자(UUID id) {
        SocialUser user = new SocialUser(AuthProvider.KAKAO, "kakao-123", "user@example.com");
        ReflectionTestUtils.setField(user, "id", id);

        return user;
    }

    @Nested
    class 사용자는_소셜_로그인을_할_수_있다 {

        @Test
        void 처음_보는_계정에_동의가_없으면_CONSENT_REQUIRED_예외() {
            // given
            authService = authService();
            소셜_검증_통과();
            willThrow(new FitsetClientErrorException(ClientErrorCode.CONSENT_REQUIRED))
                    .given(userRegistrar).findOrRegister(AuthProvider.KAKAO, "kakao-123", "user@example.com", null);

            // when & then
            assertThatThrownBy(() -> authService.login(new LoginRequest("kakao", "token", null)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.CONSENT_REQUIRED);
        }

        @Test
        void 처음_보는_소셜_계정이면_동의와_함께_가입시키고_신규로_표시한다() {
            // given
            authService = authService();
            UUID userId = UUID.randomUUID();
            소셜_검증_통과();
            RegisteredUser registered = new RegisteredUser(사용자(userId), true);
            given(userRegistrar.findOrRegister(AuthProvider.KAKAO, "kakao-123",
                    "user@example.com", ConsentFixture.allAgreed())).willReturn(registered);
            토큰_발급_스텁(userId, "access-jwt", "refresh-opaque");

            // when
            LoginResult result = authService.login(new LoginRequest("kakao", "token", ConsentFixture.allAgreed()));

            // then
            assertThat(result.token().accessToken()).isEqualTo("access-jwt");
            assertThat(result.token().refreshToken()).isEqualTo("refresh-opaque");
            assertThat(result.token().accessTokenExpiresIn()).isEqualTo(900L);
            assertThat(result.registeredUser().isNew()).isTrue();
            assertThat(result.registeredUser().user().getId()).isEqualTo(userId);
        }

        @Test
        void 이미_가입한_계정이면_신규로_표시하지_않는다() {
            // given
            authService = authService();
            UUID userId = UUID.randomUUID();
            소셜_검증_통과();
            RegisteredUser registered = new RegisteredUser(사용자(userId), false);
            given(userRegistrar.findOrRegister(AuthProvider.KAKAO, "kakao-123",
                    "user@example.com", null)).willReturn(registered);
            토큰_발급_스텁(userId, "access-jwt", "refresh-opaque");

            // when
            LoginResult result = authService.login(new LoginRequest("kakao", "token", null));

            // then
            assertThat(result.registeredUser().isNew()).isFalse();
        }

        @Test
        void 프로필_보유_여부를_함께_알려준다() {
            // given
            authService = authService();
            UUID userId = UUID.randomUUID();
            소셜_검증_통과();
            RegisteredUser registered = new RegisteredUser(사용자(userId), false);
            given(userRegistrar.findOrRegister(AuthProvider.KAKAO, "kakao-123",
                    "user@example.com", null)).willReturn(registered);
            토큰_발급_스텁(userId, "access-jwt", "refresh-opaque");
            given(userProfileRepository.existsByUserId(userId)).willReturn(true);

            // when & then
            assertThat(authService.login(new LoginRequest("kakao", "token", null)).hasProfile()).isTrue();
        }

        @Test
        void 현재_버전에_동의한_기록이_없으면_재동의가_필요하다고_알려준다() {
            // given
            authService = authService();
            UUID userId = UUID.randomUUID();
            소셜_검증_통과();
            given(userRegistrar.findOrRegister(AuthProvider.KAKAO, "kakao-123",
                    "user@example.com", null)).willReturn(new RegisteredUser(사용자(userId), false));
            토큰_발급_스텁(userId, "access-jwt", "refresh-opaque");
            given(userConsentRepository.existsByUserIdAndVersion(userId, ConsentFixture.VERSION)).willReturn(false);

            // when & then
            assertThat(authService.login(new LoginRequest("kakao", "token", null)).consentRequired()).isTrue();
        }

        @Test
        void 현재_버전에_동의했으면_재동의가_필요하지_않다() {
            // given
            authService = authService();
            UUID userId = UUID.randomUUID();
            소셜_검증_통과();
            given(userRegistrar.findOrRegister(AuthProvider.KAKAO, "kakao-123",
                    "user@example.com", null)).willReturn(new RegisteredUser(사용자(userId), false));
            토큰_발급_스텁(userId, "access-jwt", "refresh-opaque");
            given(userConsentRepository.existsByUserIdAndVersion(userId, ConsentFixture.VERSION)).willReturn(true);

            // when & then
            assertThat(authService.login(new LoginRequest("kakao", "token", null)).consentRequired()).isFalse();
        }

        private void 소셜_검증_통과() {
            given(socialIdentityVerifier.verify(AuthProvider.KAKAO, "token"))
                    .willReturn(new SocialIdentity("kakao-123", "user@example.com"));
        }

        private void 토큰_발급_스텁(UUID userId, String accessToken, String refreshToken) {
            given(authTokenManager.issue(userId)).willReturn(new AuthToken(accessToken, refreshToken, 900L));
        }
    }

    @Nested
    class 사용자는_액세스_토큰을_재발급받을_수_있다 {

        @Test
        void 저장되지_않은_refresh_토큰이면_AUTH_REFRESH_TOKEN_INVALID_예외() {
            // given
            authService = authService();
            willThrow(new FitsetClientErrorException(ClientErrorCode.AUTH_REFRESH_TOKEN_INVALID))
                    .given(authTokenManager).reissue("bad-token");

            // when & then
            assertThatThrownBy(() -> authService.refresh(new TokenRefreshRequest("bad-token")))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.AUTH_REFRESH_TOKEN_INVALID);
        }

        @Test
        void 유효하면_새_액세스_토큰과_회전된_refresh_토큰을_반환한다() {
            // given
            authService = authService();
            given(authTokenManager.reissue("old-refresh"))
                    .willReturn(new AuthToken("new-access-jwt", "new-refresh", 900L));

            // when
            AuthToken token = authService.refresh(new TokenRefreshRequest("old-refresh"));

            // then
            assertThat(token.accessToken()).isEqualTo("new-access-jwt");
            assertThat(token.refreshToken()).isEqualTo("new-refresh");
            assertThat(token.accessTokenExpiresIn()).isEqualTo(900L);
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
            verify(authTokenManager).revoke(userId);
        }

        @Test
        void 로그아웃하면_사용자의_푸시_토큰을_모두_지운다() {
            // given
            authService = authService();
            UUID userId = UUID.randomUUID();

            // when
            authService.logout(userId);

            // then
            verify(pushTokenRepository).deleteAllByUserId(userId);
        }
    }
}
