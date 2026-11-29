package com.fitset.core.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.app.repository.AppConfigRepository;
import com.fitset.core.auth.domain.AppleToken;
import com.fitset.core.auth.domain.AuthProvider;
import com.fitset.core.auth.domain.AuthToken;
import com.fitset.core.auth.domain.ConsentType;
import com.fitset.core.auth.domain.SocialIdentity;
import com.fitset.core.auth.domain.SocialUser;
import com.fitset.core.auth.domain.UserConsent;
import com.fitset.core.auth.domain.UserConsents;
import com.fitset.core.auth.dto.LoginRequest;
import com.fitset.core.auth.dto.LoginResponse;
import com.fitset.core.auth.infra.AppleTokenClient;
import com.fitset.core.auth.infra.KakaoUnlinkClient;
import com.fitset.core.auth.infra.OAuthTokenVerifiers;
import com.fitset.core.auth.repository.AppleTokenRepository;
import com.fitset.core.auth.repository.RefreshTokenRepository;
import com.fitset.core.auth.repository.UserConsentRepository;
import com.fitset.core.auth.repository.UserRepository;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.fixture.auth.ConsentFixture;
import com.fitset.fixture.user.UserFixture;
import com.fitset.global.event.UserWithdrawnEvent;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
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
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("계정 서비스")
class AccountServiceTest {

    @Mock
    OAuthTokenVerifiers oauthTokenVerifiers;

    @Mock
    AppleTokenClient appleTokenClient;

    @Mock
    UserRepository userRepository;

    @Mock
    UserProfileRepository userProfileRepository;

    @Mock
    UserConsentRepository userConsentRepository;

    @Mock
    AppleTokenRepository appleTokenRepository;

    @Mock
    TokenIssuer tokenIssuer;

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    AppConfigRepository appConfigRepository;

    @Mock
    RefreshTokenRepository refreshTokenRepository;

    @Mock
    KakaoUnlinkClient kakaoUnlinkClient;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @Spy
    SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();

    @InjectMocks
    AccountService accountService;

    private final UUID userId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        given(oauthTokenVerifiers.verify(AuthProvider.KAKAO, "token"))
                .willReturn(new SocialIdentity("kakao-123", "user@example.com"));
        given(tokenIssuer.issue(userId)).willReturn(new AuthToken("access-jwt", "refresh-opaque", 900L));
        given(userConsentRepository.findLatestByUserId(userId)).willReturn(new UserConsents(List.of()));
        given(oauthTokenVerifiers.verify(AuthProvider.APPLE, "identity-token"))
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

    private double accountCreatedCount() {
        return meterRegistry.counter("fitset.account.created").count();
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

            assertThatThrownBy(() -> accountService.login(kakaoLoginRequest()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.CONSENT_REQUIRED);
            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("동의가 있으면 가입시키고 동의를 기록하고 신규로 표시한다")
        void registersRecordsConsentAndMarksNew() {
            unknownUser();

            LoginResponse response =
                    accountService.login(new LoginRequest("kakao", "token", null, ConsentFixture.allAgreed()));

            assertThat(response.isNewUser()).isTrue();
            assertThat(response.user().id()).isEqualTo(userId);
            assertThat(response.user().email()).isEqualTo("user@example.com");
            assertThat(response.accessToken()).isEqualTo("access-jwt");
            assertThat(response.refreshToken()).isEqualTo("refresh-opaque");
            assertThat(response.accessTokenExpiresIn()).isEqualTo(900L);
            assertThat(savedConsents())
                    .extracting(UserConsent::getUserId, UserConsent::getType, UserConsent::isAgreed)
                    .containsExactly(
                            tuple(userId, ConsentType.AGE_OVER_14, true),
                            tuple(userId, ConsentType.TERMS, true),
                            tuple(userId, ConsentType.SENSITIVE_HEALTH, true),
                            tuple(userId, ConsentType.ANALYTICS, true));
        }

        @Test
        @DisplayName("가입시키면 신규 계정 수를 올린다")
        void countsAccountCreated() {
            unknownUser();

            accountService.login(new LoginRequest("kakao", "token", null, ConsentFixture.allAgreed()));

            assertThat(accountCreatedCount()).isEqualTo(1);
        }

        @Test
        @DisplayName("동의가 없어 가입시키지 않으면 신규 계정 수를 올리지 않는다")
        void notCountedWhenConsentRequired() {
            unknownUser();

            assertThatThrownBy(() -> accountService.login(kakaoLoginRequest()))
                    .isInstanceOf(FitsetErrorResponseException.class);

            assertThat(accountCreatedCount()).isZero();
        }

        @Test
        @DisplayName("동의 버전이 현재와 다르면 CONSENT_VERSION_OUTDATED 예외가 발생하고 가입시키지 않는다")
        void consentVersionOutdatedAndNotRegistered() {
            unknownUser();
            LoginRequest request = new LoginRequest("kakao", "token", null, ConsentFixture.allAgreed("2026-01-01"));

            assertThatThrownBy(() -> accountService.login(request))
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

            assertThatThrownBy(() -> accountService.login(request))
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

            LoginResponse response = accountService.login(kakaoLoginRequest());

            assertThat(response.isNewUser()).isFalse();
            verify(userRepository, never()).save(any());
            verify(userConsentRepository, never()).saveAll(any());
        }

        @Test
        @DisplayName("신규 계정 수를 올리지 않는다")
        void notCountedForRegisteredUser() {
            registeredUser();

            accountService.login(kakaoLoginRequest());

            assertThat(accountCreatedCount()).isZero();
        }

        @Test
        @DisplayName("프로필 보유 여부를 함께 알려준다")
        void tellsHasProfile() {
            registeredUser();
            given(userProfileRepository.existsByUserId(userId)).willReturn(true);

            assertThat(accountService.login(kakaoLoginRequest()).hasProfile()).isTrue();
        }

        @Test
        @DisplayName("현재 버전에 동의한 기록이 없으면 재동의가 필요하다고 알려준다")
        void requiresConsentWhenNotAgreedToCurrentVersion() {
            registeredUser();
            given(userConsentRepository.findLatestByUserId(userId)).willReturn(new UserConsents(List.of()));

            assertThat(accountService.login(kakaoLoginRequest()).consentRequired())
                    .isTrue();
        }

        @Test
        @DisplayName("현재 버전에 동의했으면 재동의가 필요하지 않다")
        void noConsentRequiredWhenAgreedToCurrentVersion() {
            registeredUser();
            given(userConsentRepository.findLatestByUserId(userId))
                    .willReturn(new UserConsents(
                            List.of(new UserConsent(userId, ConsentType.TERMS, true, ConsentFixture.VERSION))));

            assertThat(accountService.login(kakaoLoginRequest()).consentRequired())
                    .isFalse();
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

            accountService.login(appleRequest);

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

            accountService.login(appleRequest);

            assertThat(existing.getRefreshToken()).isEqualTo("new-refresh");
            verify(appleTokenRepository, never()).save(any());
        }

        @Test
        @DisplayName("교환 결과가 없으면 아무것도 저장하지 않고 로그인은 된다")
        void logsInWithoutSavingWhenNoExchangeResult() {
            registeredAppleUser();
            given(appleTokenClient.exchange(AuthProvider.APPLE, "auth-code")).willReturn(Optional.empty());

            LoginResponse response = accountService.login(appleRequest);

            assertThat(response.accessToken()).isEqualTo("access-jwt");
            verify(appleTokenRepository, never()).save(any());
        }

        @Test
        @DisplayName("동의가 없어 가입이 막히면 코드를 교환하지 않는다")
        void skipsExchangeWhenSignupBlocked() {
            given(userRepository.findByProviderAndProviderUserId(AuthProvider.APPLE, "apple-123"))
                    .willReturn(Optional.empty());

            assertThatThrownBy(() -> accountService.login(appleRequest))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.CONSENT_REQUIRED);
            verify(appleTokenClient, never()).exchange(any(), any());
        }
    }

    @Nested
    @DisplayName("탈퇴할 때")
    class Withdraw {

        @Test
        @DisplayName("탈퇴 이벤트로 다른 영역의 데이터를 지우게 한 다음에 계정을 삭제한다")
        void publishesWithdrawnEventThenDeletesAccount() {
            given(userRepository.findById(userId)).willReturn(Optional.of(UserFixture.userEntity()));

            accountService.withdraw(userId);

            InOrder order = inOrder(eventPublisher, userRepository);
            order.verify(eventPublisher).publishEvent(new UserWithdrawnEvent(userId));
            order.verify(userRepository).deleteById(userId);
            verify(refreshTokenRepository).deleteByUserId(userId);
            verify(appleTokenRepository).deleteByUserId(userId);
            verify(userConsentRepository).deleteAllByUserId(userId);
        }

        @Test
        @DisplayName("카카오 계정이면 카카오 연결도 끊는다")
        void unlinksKakaoWhenKakaoAccount() {
            SocialUser kakaoUser = new SocialUser(AuthProvider.KAKAO, "kakao-123", "user@example.com");
            given(userRepository.findById(userId)).willReturn(Optional.of(kakaoUser));

            accountService.withdraw(userId);

            verify(kakaoUnlinkClient).unlink("kakao-123");
        }

        @Test
        @DisplayName("카카오 계정이 아니면 카카오 연결 끊기를 호출하지 않는다")
        void skipsKakaoUnlinkWhenNotKakao() {
            SocialUser appleUser = new SocialUser(AuthProvider.APPLE, "apple-123", "user@example.com");
            given(userRepository.findById(userId)).willReturn(Optional.of(appleUser));

            accountService.withdraw(userId);

            verify(kakaoUnlinkClient, never()).unlink(any());
        }

        @Test
        @DisplayName("계정이 이미 없어도 남은 데이터는 지우고 연결 끊기는 하지 않는다")
        void deletesRemainingDataWithoutUnlinkWhenAccountMissing() {
            given(userRepository.findById(userId)).willReturn(Optional.empty());

            accountService.withdraw(userId);

            verify(userRepository).deleteById(userId);
            verify(kakaoUnlinkClient, never()).unlink(any());
        }

        @Test
        @DisplayName("애플 refresh token 을 보관하고 있으면 revoke 하고 지운다")
        void revokesAndDeletesAppleToken() {
            given(userRepository.findById(userId))
                    .willReturn(Optional.of(new SocialUser(AuthProvider.APPLE, "apple-123", "user@example.com")));
            given(appleTokenRepository.findByUserId(userId))
                    .willReturn(Optional.of(new AppleToken(userId, "apple-refresh")));

            accountService.withdraw(userId);

            verify(appleTokenClient).revoke("apple-refresh");
            verify(appleTokenRepository).deleteByUserId(userId);
        }

        @Test
        @DisplayName("보관한 애플 토큰이 없으면 revoke 를 부르지 않는다")
        void skipsAppleRevokeWhenNoToken() {
            given(userRepository.findById(userId))
                    .willReturn(Optional.of(new SocialUser(AuthProvider.APPLE, "apple-123", "user@example.com")));
            given(appleTokenRepository.findByUserId(userId)).willReturn(Optional.empty());

            accountService.withdraw(userId);

            verify(appleTokenClient, never()).revoke(any());
        }
    }
}
