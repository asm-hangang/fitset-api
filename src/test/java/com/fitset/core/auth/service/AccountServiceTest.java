package com.fitset.core.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.app.domain.AppConfig;
import com.fitset.core.auth.domain.AppleToken;
import com.fitset.core.auth.domain.AuthProvider;
import com.fitset.core.auth.domain.ConsentType;
import com.fitset.core.auth.domain.RegisteredUser;
import com.fitset.core.auth.domain.SocialIdentity;
import com.fitset.core.auth.domain.SocialUser;
import com.fitset.core.auth.domain.UserConsent;
import com.fitset.core.auth.domain.WithdrawnExternalAccount;
import com.fitset.core.auth.infra.AppleTokenClient;
import com.fitset.core.auth.infra.KakaoUnlinkClient;
import com.fitset.core.auth.infra.OAuthTokenVerifiers;
import com.fitset.core.auth.repository.AppleTokenRepository;
import com.fitset.core.auth.repository.RefreshTokenRepository;
import com.fitset.core.auth.repository.UserConsentRepository;
import com.fitset.core.auth.repository.UserRepository;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.fixture.auth.ConsentFixture;
import com.fitset.global.event.UserWithdrawnEvent;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("계정 서비스")
class AccountServiceTest {

    @Mock
    OAuthTokenVerifiers oauthTokenVerifiers;

    @Mock
    AppleTokenClient appleTokenClient;

    @Mock
    UserRepository userRepository;

    @Mock
    UserConsentRepository userConsentRepository;

    @Mock
    AppleTokenRepository appleTokenRepository;

    @Mock
    RefreshTokenRepository refreshTokenRepository;

    @Mock
    KakaoUnlinkClient kakaoUnlinkClient;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @Spy
    SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();

    @Mock
    UserProfileRepository userProfileRepository;

    @InjectMocks
    AccountService accountService;

    private final UUID userId = UUID.randomUUID();
    private final AppConfig appConfig = AppConfig.initial();
    private final SocialIdentity kakaoIdentity = new SocialIdentity("kakao-123", "user@example.com");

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
    }

    private void unknownUserSaveSucceeds() {
        unknownUser();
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

            assertThatThrownBy(() -> accountService.loginOrRegister(AuthProvider.KAKAO, kakaoIdentity, null, appConfig))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.CONSENT_REQUIRED);
            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("동의가 있으면 가입시키고 동의를 기록하고 신규로 표시한다")
        void registersRecordsConsentAndMarksNew() {
            unknownUserSaveSucceeds();

            RegisteredUser registeredUser = accountService.loginOrRegister(
                    AuthProvider.KAKAO, kakaoIdentity, ConsentFixture.allAgreed(), appConfig);

            assertThat(registeredUser.isNew()).isTrue();
            assertThat(registeredUser.userId()).isEqualTo(userId);
            assertThat(registeredUser.user().getEmail()).isEqualTo("user@example.com");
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
            unknownUserSaveSucceeds();

            accountService.loginOrRegister(AuthProvider.KAKAO, kakaoIdentity, ConsentFixture.allAgreed(), appConfig);

            assertThat(accountCreatedCount()).isEqualTo(1);
        }

        @Test
        @DisplayName("동의가 없어 가입시키지 않으면 신규 계정 수를 올리지 않는다")
        void notCountedWhenConsentRequired() {
            unknownUser();

            assertThatThrownBy(() -> accountService.loginOrRegister(AuthProvider.KAKAO, kakaoIdentity, null, appConfig))
                    .isInstanceOf(FitsetErrorResponseException.class);

            assertThat(accountCreatedCount()).isZero();
        }

        @Test
        @DisplayName("동의 버전이 현재와 다르면 CONSENT_VERSION_OUTDATED 예외가 발생하고 가입시키지 않는다")
        void consentVersionOutdatedAndNotRegistered() {
            unknownUser();

            assertThatThrownBy(() -> accountService.loginOrRegister(
                            AuthProvider.KAKAO, kakaoIdentity, ConsentFixture.allAgreed("2026-01-01"), appConfig))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.CONSENT_VERSION_OUTDATED);
            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("필수 항목을 거부하면 CONSENT_REQUIRED 예외가 발생하고 동의를 남기지 않는다")
        void consentRequiredAndNoConsentSavedWhenRequiredDeclined() {
            unknownUserSaveSucceeds();

            assertThatThrownBy(() -> accountService.loginOrRegister(
                            AuthProvider.KAKAO, kakaoIdentity, ConsentFixture.withoutSensitiveHealth(), appConfig))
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

            RegisteredUser registeredUser =
                    accountService.loginOrRegister(AuthProvider.KAKAO, kakaoIdentity, null, appConfig);

            assertThat(registeredUser.isNew()).isFalse();
            verify(userRepository, never()).save(any());
            verify(userConsentRepository, never()).saveAll(any());
        }

        @Test
        @DisplayName("신규 계정 수를 올리지 않는다")
        void notCountedForRegisteredUser() {
            registeredUser();

            accountService.loginOrRegister(AuthProvider.KAKAO, kakaoIdentity, null, appConfig);

            assertThat(accountCreatedCount()).isZero();
        }
    }

    @Nested
    @DisplayName("애플 토큰을 저장할 때")
    class SaveAppleToken {

        @Test
        @DisplayName("보관한 토큰이 없으면 새로 저장한다")
        void savesNewWhenMissing() {
            given(appleTokenRepository.findByUserId(userId)).willReturn(Optional.empty());
            given(appleTokenRepository.save(any())).willAnswer(invocation -> invocation.getArgument(0));

            accountService.saveAppleToken(userId, "apple-refresh");

            ArgumentCaptor<AppleToken> captor = ArgumentCaptor.forClass(AppleToken.class);
            verify(appleTokenRepository).save(captor.capture());
            assertThat(captor.getValue().getUserId()).isEqualTo(userId);
            assertThat(captor.getValue().getRefreshToken()).isEqualTo("apple-refresh");
        }

        @Test
        @DisplayName("이미 보관한 토큰이 있으면 새 값으로 덮어쓴다")
        void overwritesExistingToken() {
            AppleToken existing = new AppleToken(userId, "old-refresh");
            given(appleTokenRepository.findByUserId(userId)).willReturn(Optional.of(existing));

            accountService.saveAppleToken(userId, "new-refresh");

            assertThat(existing.getRefreshToken()).isEqualTo("new-refresh");
            verify(appleTokenRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("계정을 삭제할 때")
    class DeleteAccount {

        @Test
        @DisplayName("탈퇴 이벤트로 다른 영역의 데이터를 지우게 한 다음에 계정을 삭제한다")
        void publishesWithdrawnEventThenDeletesAccount() {
            SocialUser kakaoUser = new SocialUser(AuthProvider.KAKAO, "kakao-123", "user@example.com");
            given(userRepository.findById(userId)).willReturn(Optional.of(kakaoUser));
            given(appleTokenRepository.findByUserId(userId)).willReturn(Optional.empty());

            WithdrawnExternalAccount externalAccount = accountService.deleteAccount(userId);

            InOrder order = inOrder(userProfileRepository, eventPublisher, userRepository);
            order.verify(userProfileRepository).lockForWithdrawal(userId);
            order.verify(eventPublisher).publishEvent(new UserWithdrawnEvent(userId));
            order.verify(userRepository).deleteById(userId);
            verify(refreshTokenRepository).deleteByUserId(userId);
            verify(appleTokenRepository).deleteByUserId(userId);
            verify(userConsentRepository).deleteAllByUserId(userId);
            assertThat(externalAccount.kakaoProviderUserId()).isEqualTo("kakao-123");
            assertThat(externalAccount.appleRefreshToken()).isNull();
        }

        @Test
        @DisplayName("계정이 이미 없어도 남은 데이터는 지우고 외부 해제 정보는 비어 있다")
        void deletesRemainingDataWhenAccountMissing() {
            given(userRepository.findById(userId)).willReturn(Optional.empty());
            given(appleTokenRepository.findByUserId(userId)).willReturn(Optional.empty());

            WithdrawnExternalAccount externalAccount = accountService.deleteAccount(userId);

            verify(userRepository).deleteById(userId);
            assertThat(externalAccount.kakaoProviderUserId()).isNull();
            assertThat(externalAccount.appleRefreshToken()).isNull();
        }

        @Test
        @DisplayName("애플 계정이고 토큰이 있으면 애플 refresh token 만 돌려준다")
        void returnsAppleRefreshTokenOnlyForAppleUser() {
            given(userRepository.findById(userId))
                    .willReturn(Optional.of(new SocialUser(AuthProvider.APPLE, "apple-123", "user@example.com")));
            given(appleTokenRepository.findByUserId(userId))
                    .willReturn(Optional.of(new AppleToken(userId, "apple-refresh")));

            WithdrawnExternalAccount externalAccount = accountService.deleteAccount(userId);

            assertThat(externalAccount.kakaoProviderUserId()).isNull();
            assertThat(externalAccount.appleRefreshToken()).isEqualTo("apple-refresh");
        }
    }

    @Nested
    @DisplayName("외부 계정 연결을 끊을 때")
    class UnlinkExternalAccount {

        @Test
        @DisplayName("카카오 계정이면 카카오 연결 끊기를 호출한다")
        void unlinksKakao() {
            accountService.unlinkExternalAccount(new WithdrawnExternalAccount("kakao-123", null));

            verify(kakaoUnlinkClient).unlink("kakao-123");
            verify(appleTokenClient, never()).revoke(any());
        }

        @Test
        @DisplayName("애플 refresh token 이 있으면 revoke 를 호출한다")
        void revokesAppleToken() {
            accountService.unlinkExternalAccount(new WithdrawnExternalAccount(null, "apple-refresh"));

            verify(appleTokenClient).revoke("apple-refresh");
            verify(kakaoUnlinkClient, never()).unlink(any());
        }

        @Test
        @DisplayName("둘 다 없으면 아무 외부 호출도 하지 않는다")
        void skipsExternalCallsWhenEmpty() {
            accountService.unlinkExternalAccount(new WithdrawnExternalAccount(null, null));

            verify(kakaoUnlinkClient, never()).unlink(any());
            verify(appleTokenClient, never()).revoke(any());
        }
    }
}
