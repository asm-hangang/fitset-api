package com.fitset.api.auth.login;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.auth.login.dto.LoginRequest;
import com.fitset.api.auth.login.dto.LoginResponse;
import com.fitset.api.auth.login.dto.TokenRefreshRequest;
import com.fitset.api.auth.login.dto.TokenResponse;
import com.fitset.api.auth.login.service.TokenIssueService;
import com.fitset.api.fixture.auth.ConsentFixture;
import com.fitset.core.domain.appconfig.AppConfigRepository;
import com.fitset.core.domain.auth.account.AuthProvider;
import com.fitset.core.domain.auth.account.SocialIdentity;
import com.fitset.core.domain.auth.account.SocialUser;
import com.fitset.core.domain.auth.account.UserRepository;
import com.fitset.core.domain.auth.consent.ConsentType;
import com.fitset.core.domain.auth.consent.UserConsent;
import com.fitset.core.domain.auth.consent.UserConsentRepository;
import com.fitset.core.domain.auth.token.AppleToken;
import com.fitset.core.domain.auth.token.AppleTokenRepository;
import com.fitset.core.domain.auth.token.AuthToken;
import com.fitset.core.domain.auth.token.RefreshToken;
import com.fitset.core.domain.auth.token.RefreshTokenRepository;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.notification.PushTokenRepository;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.infra.jwt.JwtProvider;
import com.fitset.core.infra.jwt.RefreshTokenGenerator;
import com.fitset.core.infra.oauth.AppleTokenClient;
import com.fitset.core.infra.oauth.SocialIdentityVerifier;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LoginServiceTest {

    @Mock SocialIdentityVerifier socialIdentityVerifier;
    @Mock AppleTokenClient appleTokenClient;
    @Mock JwtProvider jwtProvider;
    @Mock RefreshTokenGenerator refreshTokenGenerator;
    @Mock UserRepository userRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock UserConsentRepository userConsentRepository;
    @Mock AppleTokenRepository appleTokenRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) RefreshTokenRepository refreshTokenRepository;
    @Mock PushTokenRepository pushTokenRepository;
    @Mock TokenIssueService tokenIssueService;
    @Mock(answer = Answers.CALLS_REAL_METHODS) AppConfigRepository appConfigRepository;
    @InjectMocks LoginService loginService;

    private final UUID userId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        given(socialIdentityVerifier.verify(AuthProvider.KAKAO, "token"))
                .willReturn(new SocialIdentity("kakao-123", "user@example.com"));
        given(tokenIssueService.issue(userId)).willReturn(new AuthToken("access-jwt", "refresh-opaque", 900L));
        given(socialIdentityVerifier.verify(AuthProvider.APPLE, "identity-token"))
                .willReturn(new SocialIdentity("apple-123", "user@privaterelay.appleid.com"));
    }

    private LoginRequest 카카오_로그인() {
        return new LoginRequest("kakao", "token", null, null);
    }

    private void 가입된_애플_사용자가_있다() {
        SocialUser user = new SocialUser(AuthProvider.APPLE, "apple-123", "user@privaterelay.appleid.com");
        ReflectionTestUtils.setField(user, "id", userId);
        given(userRepository.findByProviderAndProviderUserId(AuthProvider.APPLE, "apple-123"))
                .willReturn(Optional.of(user));
    }

    private SocialUser 사용자() {
        SocialUser user = new SocialUser(AuthProvider.KAKAO, "kakao-123", "user@example.com");
        ReflectionTestUtils.setField(user, "id", userId);

        return user;
    }

    private void 가입된_사용자가_있다() {
        given(userRepository.findByProviderAndProviderUserId(AuthProvider.KAKAO, "kakao-123"))
                .willReturn(Optional.of(사용자()));
    }

    private void 처음_보는_사용자다() {
        given(userRepository.findByProviderAndProviderUserId(AuthProvider.KAKAO, "kakao-123"))
                .willReturn(Optional.empty());
        given(userRepository.save(any())).willAnswer(invocation -> {
            SocialUser user = invocation.getArgument(0);
            ReflectionTestUtils.setField(user, "id", userId);
            return user;
        });
    }

    @Nested
    class 처음_보는_소셜_계정은_동의해야_가입된다 {

        @Test
        void 동의가_없으면_CONSENT_REQUIRED_예외이고_가입시키지_않는다() {
            처음_보는_사용자다();

            assertThatThrownBy(() -> loginService.login(카카오_로그인()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.CONSENT_REQUIRED);
            verify(userRepository, never()).save(any());
        }

        @Test
        void 동의가_있으면_가입시키고_동의를_기록하고_신규로_표시한다() {
            처음_보는_사용자다();

            LoginResponse response = loginService.login(new LoginRequest("kakao", "token", null, ConsentFixture.allAgreed()));

            assertThat(response.isNewUser()).isTrue();
            assertThat(response.user().id()).isEqualTo(userId);
            assertThat(response.user().email()).isEqualTo("user@example.com");
            assertThat(response.accessToken()).isEqualTo("access-jwt");
            assertThat(response.refreshToken()).isEqualTo("refresh-opaque");
            assertThat(response.accessTokenExpiresIn()).isEqualTo(900L);
            assertThat(savedConsents()).extracting(UserConsent::getUserId, UserConsent::getType, UserConsent::isAgreed)
                    .containsExactly(
                            tuple(userId, ConsentType.AGE_OVER_14, true),
                            tuple(userId, ConsentType.TERMS, true),
                            tuple(userId, ConsentType.SENSITIVE_HEALTH, true),
                            tuple(userId, ConsentType.ANALYTICS, true));
        }

        @Test
        void 동의_버전이_현재와_다르면_CONSENT_VERSION_OUTDATED_예외이고_가입시키지_않는다() {
            처음_보는_사용자다();
            LoginRequest request = new LoginRequest("kakao", "token", null, ConsentFixture.allAgreed("2026-01-01"));

            assertThatThrownBy(() -> loginService.login(request))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.CONSENT_VERSION_OUTDATED);
            verify(userRepository, never()).save(any());
        }

        @Test
        void 필수_항목을_거부하면_CONSENT_REQUIRED_예외이고_동의를_남기지_않는다() {
            처음_보는_사용자다();
            LoginRequest request = new LoginRequest("kakao", "token", null, ConsentFixture.withoutSensitiveHealth());

            assertThatThrownBy(() -> loginService.login(request))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.CONSENT_REQUIRED);
            verify(userConsentRepository, never()).saveAll(any());
        }

        @SuppressWarnings("unchecked")
        private List<UserConsent> savedConsents() {
            ArgumentCaptor<Iterable<UserConsent>> captor = ArgumentCaptor.forClass(Iterable.class);
            verify(userConsentRepository).saveAll(captor.capture());

            return (List<UserConsent>) captor.getValue();
        }
    }

    @Nested
    class 이미_가입한_계정은_그대로_로그인한다 {

        @Test
        void 동의_없이도_로그인되고_신규로_표시하지_않는다() {
            가입된_사용자가_있다();

            LoginResponse response = loginService.login(카카오_로그인());

            assertThat(response.isNewUser()).isFalse();
            verify(userRepository, never()).save(any());
            verify(userConsentRepository, never()).saveAll(any());
        }

        @Test
        void 프로필_보유_여부를_함께_알려준다() {
            가입된_사용자가_있다();
            given(userProfileRepository.existsByUserId(userId)).willReturn(true);

            assertThat(loginService.login(카카오_로그인()).hasProfile()).isTrue();
        }

        @Test
        void 현재_버전에_동의한_기록이_없으면_재동의가_필요하다고_알려준다() {
            가입된_사용자가_있다();
            given(userConsentRepository.findLatestByUserId(userId)).willReturn(List.of());

            assertThat(loginService.login(카카오_로그인()).consentRequired()).isTrue();
        }

        @Test
        void 현재_버전에_동의했으면_재동의가_필요하지_않다() {
            가입된_사용자가_있다();
            given(userConsentRepository.findLatestByUserId(userId))
                    .willReturn(List.of(new UserConsent(userId, ConsentType.TERMS, true, ConsentFixture.VERSION)));

            assertThat(loginService.login(카카오_로그인()).consentRequired()).isFalse();
        }
    }

    @Nested
    class 애플_로그인은_authorization_code_를_교환해_refresh_token_을_보관한다 {

        private final LoginRequest appleRequest = new LoginRequest("apple", "identity-token", "auth-code", null);

        @Test
        void 교환에_성공하면_새_토큰을_저장한다() {
            가입된_애플_사용자가_있다();
            given(appleTokenClient.exchange(AuthProvider.APPLE, "auth-code")).willReturn(Optional.of("apple-refresh"));
            given(appleTokenRepository.findByUserId(userId)).willReturn(Optional.empty());
            given(appleTokenRepository.save(any())).willAnswer(invocation -> invocation.getArgument(0));

            loginService.login(appleRequest);

            ArgumentCaptor<AppleToken> captor = ArgumentCaptor.forClass(AppleToken.class);
            verify(appleTokenRepository).save(captor.capture());
            assertThat(captor.getValue().getUserId()).isEqualTo(userId);
            assertThat(captor.getValue().getRefreshToken()).isEqualTo("apple-refresh");
        }

        @Test
        void 이미_보관한_토큰이_있으면_새_값으로_덮어쓴다() {
            가입된_애플_사용자가_있다();
            AppleToken existing = new AppleToken(userId, "old-refresh");
            given(appleTokenClient.exchange(AuthProvider.APPLE, "auth-code")).willReturn(Optional.of("new-refresh"));
            given(appleTokenRepository.findByUserId(userId)).willReturn(Optional.of(existing));

            loginService.login(appleRequest);

            assertThat(existing.getRefreshToken()).isEqualTo("new-refresh");
            verify(appleTokenRepository, never()).save(any());
        }

        @Test
        void 교환_결과가_없으면_아무것도_저장하지_않고_로그인은_된다() {
            가입된_애플_사용자가_있다();
            given(appleTokenClient.exchange(AuthProvider.APPLE, "auth-code")).willReturn(Optional.empty());

            LoginResponse response = loginService.login(appleRequest);

            assertThat(response.accessToken()).isEqualTo("access-jwt");
            verify(appleTokenRepository, never()).save(any());
        }

        @Test
        void 동의가_없어_가입이_막히면_코드를_교환하지_않는다() {
            given(userRepository.findByProviderAndProviderUserId(AuthProvider.APPLE, "apple-123"))
                    .willReturn(Optional.empty());

            assertThatThrownBy(() -> loginService.login(appleRequest))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.CONSENT_REQUIRED);
            verify(appleTokenClient, never()).exchange(any(), any());
        }
    }

    @Nested
    class 사용자는_액세스_토큰을_재발급받을_수_있다 {

        @Test
        void 저장되지_않은_refresh_토큰이면_AUTH_REFRESH_TOKEN_INVALID_예외() {
            given(refreshTokenRepository.findByTokenValue("bad-token")).willReturn(Optional.empty());

            assertThatThrownBy(() -> loginService.refresh(new TokenRefreshRequest("bad-token")))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.AUTH_REFRESH_TOKEN_INVALID);
        }

        @Test
        void 만료된_refresh_토큰이면_AUTH_REFRESH_TOKEN_EXPIRED_예외() {
            RefreshToken expired = new RefreshToken(
                    UUID.randomUUID(), "refresh-opaque", Instant.now().minus(1, ChronoUnit.DAYS));
            given(refreshTokenRepository.findByTokenValue("refresh-opaque")).willReturn(Optional.of(expired));

            assertThatThrownBy(() -> loginService.refresh(new TokenRefreshRequest("refresh-opaque")))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.AUTH_REFRESH_TOKEN_EXPIRED);
        }

        @Test
        void 유효하면_저장된_토큰을_새_값으로_교체하고_새_액세스_토큰과_함께_Bearer_로_돌려준다() {
            Instant newExpiresAt = Instant.now().plus(30, ChronoUnit.DAYS);
            RefreshToken stored = new RefreshToken(userId, "old-refresh", Instant.now().plus(1, ChronoUnit.DAYS));
            given(refreshTokenRepository.findByTokenValue("old-refresh")).willReturn(Optional.of(stored));
            given(refreshTokenGenerator.generate()).willReturn("new-refresh");
            given(refreshTokenGenerator.expiresAt()).willReturn(newExpiresAt);
            given(jwtProvider.createAccessToken(userId)).willReturn("new-access-jwt");
            given(jwtProvider.getAccessTokenTtlSeconds()).willReturn(900L);

            TokenResponse response = loginService.refresh(new TokenRefreshRequest("old-refresh"));

            assertThat(response.tokenType()).isEqualTo("Bearer");
            assertThat(response.accessToken()).isEqualTo("new-access-jwt");
            assertThat(response.refreshToken()).isEqualTo("new-refresh");
            assertThat(response.accessTokenExpiresIn()).isEqualTo(900L);
            assertThat(stored.getTokenValue()).isEqualTo("new-refresh");
            assertThat(stored.getExpiresAt()).isEqualTo(newExpiresAt);
        }
    }

    @Nested
    class 사용자는_로그아웃할_수_있다 {

        @Test
        void 로그아웃하면_refresh_토큰을_폐기하고_푸시_토큰을_모두_지운다() {
            loginService.logout(userId);

            verify(refreshTokenRepository).deleteByUserId(userId);
            verify(pushTokenRepository).deleteAllByUserId(userId);
        }
    }
}
