package com.fitset.domain.auth.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.dto.LoginRequest;
import com.fitset.api.dto.LoginResponse;
import com.fitset.api.dto.TokenRefreshRequest;
import com.fitset.api.dto.TokenResponse;
import com.fitset.domain.appconfig.AppConfigRepository;
import com.fitset.domain.auth.consent.ConsentType;
import com.fitset.domain.auth.consent.UserConsent;
import com.fitset.domain.auth.consent.UserConsentRepository;
import com.fitset.domain.auth.consent.UserConsents;
import com.fitset.domain.auth.token.AppleToken;
import com.fitset.domain.auth.token.AppleTokenRepository;
import com.fitset.domain.auth.token.AuthToken;
import com.fitset.domain.auth.token.RefreshToken;
import com.fitset.domain.auth.token.RefreshTokenRepository;
import com.fitset.domain.auth.token.TokenIssueService;
import com.fitset.domain.notification.PushTokenRepository;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.fixture.auth.ConsentFixture;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetErrorResponseException;
import com.fitset.global.infra.oauth.AppleTokenClient;
import com.fitset.global.infra.oauth.SocialIdentityVerifier;
import com.fitset.global.security.JwtProvider;
import com.fitset.global.security.RefreshTokenGenerator;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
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
@DisplayName("로그인 서비스")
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
        given(userConsentRepository.findLatestByUserId(userId)).willReturn(new UserConsents(List.of()));
        given(socialIdentityVerifier.verify(AuthProvider.APPLE, "identity-token"))
                .willReturn(new SocialIdentity("apple-123", "user@privaterelay.appleid.com"));
    }

    private LoginRequest kakaoLoginRequest() {
        return new LoginRequest("kakao", "token", null, null);
    }

    private void registeredAppleUser() {
        SocialUser user = new SocialUser(AuthProvider.APPLE, "apple-123", "user@privaterelay.appleid.com");
        ReflectionTestUtils.setField(user, "id", userId);
        given(userRepository.findByProviderAndProviderUserId(AuthProvider.APPLE, "apple-123"))
                .willReturn(Optional.of(user));
    }

    private SocialUser user() {
        SocialUser user = new SocialUser(AuthProvider.KAKAO, "kakao-123", "user@example.com");
        ReflectionTestUtils.setField(user, "id", userId);

        return user;
    }

    private void registeredUser() {
        given(userRepository.findByProviderAndProviderUserId(AuthProvider.KAKAO, "kakao-123"))
                .willReturn(Optional.of(user()));
    }

    private void unknownUser() {
        given(userRepository.findByProviderAndProviderUserId(AuthProvider.KAKAO, "kakao-123"))
                .willReturn(Optional.empty());
        given(userRepository.save(any())).willAnswer(invocation -> {
            SocialUser user = invocation.getArgument(0);
            ReflectionTestUtils.setField(user, "id", userId);
            return user;
        });
    }

    @Nested
    @DisplayName("처음 보는 소셜 계정으로 로그인할 때")
    class LoginNewUser {

        @Test
        @DisplayName("동의가 없으면 CONSENT_REQUIRED 예외가 발생하고 가입시키지 않는다")
        void consentRequiredAndNotRegisteredWhenNoConsent() {
            unknownUser();

            assertThatThrownBy(() -> loginService.login(kakaoLoginRequest()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.CONSENT_REQUIRED);
            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("동의가 있으면 가입시키고 동의를 기록하고 신규로 표시한다")
        void registersRecordsConsentAndMarksNew() {
            unknownUser();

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
        @DisplayName("동의 버전이 현재와 다르면 CONSENT_VERSION_OUTDATED 예외가 발생하고 가입시키지 않는다")
        void consentVersionOutdatedAndNotRegistered() {
            unknownUser();
            LoginRequest request = new LoginRequest("kakao", "token", null, ConsentFixture.allAgreed("2026-01-01"));

            assertThatThrownBy(() -> loginService.login(request))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.CONSENT_VERSION_OUTDATED);
            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("필수 항목을 거부하면 CONSENT_REQUIRED 예외가 발생하고 동의를 남기지 않는다")
        void consentRequiredAndNoConsentSavedWhenRequiredDeclined() {
            unknownUser();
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
    @DisplayName("이미 가입한 계정으로 로그인할 때")
    class LoginRegisteredUser {

        @Test
        @DisplayName("동의 없이도 로그인되고 신규로 표시하지 않는다")
        void logsInWithoutConsentAndNotNew() {
            registeredUser();

            LoginResponse response = loginService.login(kakaoLoginRequest());

            assertThat(response.isNewUser()).isFalse();
            verify(userRepository, never()).save(any());
            verify(userConsentRepository, never()).saveAll(any());
        }

        @Test
        @DisplayName("프로필 보유 여부를 함께 알려준다")
        void tellsHasProfile() {
            registeredUser();
            given(userProfileRepository.existsByUserId(userId)).willReturn(true);

            assertThat(loginService.login(kakaoLoginRequest()).hasProfile()).isTrue();
        }

        @Test
        @DisplayName("현재 버전에 동의한 기록이 없으면 재동의가 필요하다고 알려준다")
        void requiresConsentWhenNotAgreedToCurrentVersion() {
            registeredUser();
            given(userConsentRepository.findLatestByUserId(userId)).willReturn(new UserConsents(List.of()));

            assertThat(loginService.login(kakaoLoginRequest()).consentRequired()).isTrue();
        }

        @Test
        @DisplayName("현재 버전에 동의했으면 재동의가 필요하지 않다")
        void noConsentRequiredWhenAgreedToCurrentVersion() {
            registeredUser();
            given(userConsentRepository.findLatestByUserId(userId))
                    .willReturn(new UserConsents(
                            List.of(new UserConsent(userId, ConsentType.TERMS, true, ConsentFixture.VERSION))));

            assertThat(loginService.login(kakaoLoginRequest()).consentRequired()).isFalse();
        }
    }

    @Nested
    @DisplayName("애플로 로그인할 때")
    class LoginWithApple {

        private final LoginRequest appleRequest = new LoginRequest("apple", "identity-token", "auth-code", null);

        @Test
        @DisplayName("교환에 성공하면 새 토큰을 저장한다")
        void savesTokenWhenExchangeSucceeds() {
            registeredAppleUser();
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
        @DisplayName("이미 보관한 토큰이 있으면 새 값으로 덮어쓴다")
        void overwritesExistingToken() {
            registeredAppleUser();
            AppleToken existing = new AppleToken(userId, "old-refresh");
            given(appleTokenClient.exchange(AuthProvider.APPLE, "auth-code")).willReturn(Optional.of("new-refresh"));
            given(appleTokenRepository.findByUserId(userId)).willReturn(Optional.of(existing));

            loginService.login(appleRequest);

            assertThat(existing.getRefreshToken()).isEqualTo("new-refresh");
            verify(appleTokenRepository, never()).save(any());
        }

        @Test
        @DisplayName("교환 결과가 없으면 아무것도 저장하지 않고 로그인은 된다")
        void logsInWithoutSavingWhenNoExchangeResult() {
            registeredAppleUser();
            given(appleTokenClient.exchange(AuthProvider.APPLE, "auth-code")).willReturn(Optional.empty());

            LoginResponse response = loginService.login(appleRequest);

            assertThat(response.accessToken()).isEqualTo("access-jwt");
            verify(appleTokenRepository, never()).save(any());
        }

        @Test
        @DisplayName("동의가 없어 가입이 막히면 코드를 교환하지 않는다")
        void skipsExchangeWhenSignupBlocked() {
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
    @DisplayName("액세스 토큰을 재발급할 때")
    class Refresh {

        @Test
        @DisplayName("저장되지 않은 refresh 토큰이면 AUTH_REFRESH_TOKEN_INVALID 예외가 발생한다")
        void refreshTokenInvalidWhenNotStored() {
            given(refreshTokenRepository.findByTokenValue("bad-token")).willReturn(Optional.empty());

            assertThatThrownBy(() -> loginService.refresh(new TokenRefreshRequest("bad-token")))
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

            assertThatThrownBy(() -> loginService.refresh(new TokenRefreshRequest("refresh-opaque")))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.AUTH_REFRESH_TOKEN_EXPIRED);
        }

        @Test
        @DisplayName("유효하면 저장된 토큰을 새 값으로 교체하고 새 액세스 토큰과 함께 Bearer 로 돌려준다")
        void rotatesTokenAndReturnsBearer() {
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
    @DisplayName("로그아웃할 때")
    class Logout {

        @Test
        @DisplayName("로그아웃하면 refresh 토큰을 폐기하고 푸시 토큰을 모두 지운다")
        void revokesRefreshTokenAndDeletesPushTokens() {
            loginService.logout(userId);

            verify(refreshTokenRepository).deleteByUserId(userId);
            verify(pushTokenRepository).deleteAllByUserId(userId);
        }
    }
}
