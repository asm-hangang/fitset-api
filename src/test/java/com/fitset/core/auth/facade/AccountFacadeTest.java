package com.fitset.core.auth.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.app.domain.AppConfig;
import com.fitset.core.app.service.AppConfigService;
import com.fitset.core.auth.domain.AuthProvider;
import com.fitset.core.auth.domain.AuthToken;
import com.fitset.core.auth.domain.ConsentType;
import com.fitset.core.auth.domain.RegisteredUser;
import com.fitset.core.auth.domain.SocialIdentity;
import com.fitset.core.auth.domain.SocialUser;
import com.fitset.core.auth.domain.UserConsent;
import com.fitset.core.auth.domain.UserConsents;
import com.fitset.core.auth.domain.WithdrawnExternalAccount;
import com.fitset.core.auth.dto.LoginRequest;
import com.fitset.core.auth.dto.LoginResponse;
import com.fitset.core.auth.service.AccountService;
import com.fitset.core.auth.service.ConsentService;
import com.fitset.core.auth.service.TokenService;
import com.fitset.core.user.service.ProfileService;
import com.fitset.fixture.auth.ConsentFixture;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("계정 파사드")
class AccountFacadeTest {

    @Mock
    AccountService accountService;

    @Mock
    ConsentService consentService;

    @Mock
    TokenService tokenService;

    @Mock
    AppConfigService appConfigService;

    @Mock
    ProfileService profileService;

    @InjectMocks
    AccountFacade accountFacade;

    private final UUID userId = UUID.randomUUID();
    private final AppConfig appConfig = AppConfig.initial();

    private SocialUser socialUser(AuthProvider provider, String providerUserId) {
        SocialUser user = new SocialUser(provider, providerUserId, "user@example.com");
        ReflectionTestUtils.setField(user, "id", userId);

        return user;
    }

    @Nested
    @DisplayName("로그인할 때")
    class Login {

        private final LoginRequest kakaoRequest = new LoginRequest("kakao", "token", null, null);
        private final SocialIdentity kakaoIdentity = new SocialIdentity("kakao-123", "user@example.com");

        @Test
        @DisplayName("토큰과 사용자 정보와 프로필 보유 여부를 함께 돌려준다")
        void combinesTokenUserAndHasProfile() {
            given(accountService.verifyOAuth(AuthProvider.KAKAO, "token")).willReturn(kakaoIdentity);
            given(appConfigService.getCurrentConfig()).willReturn(appConfig);
            given(accountService.loginOrRegister(AuthProvider.KAKAO, kakaoIdentity, null, appConfig))
                    .willReturn(new RegisteredUser(socialUser(AuthProvider.KAKAO, "kakao-123"), false));
            given(accountService.exchangeAppleToken(AuthProvider.KAKAO, null)).willReturn(Optional.empty());
            given(tokenService.issue(userId)).willReturn(new AuthToken("access-jwt", "refresh-opaque", 900L));
            given(profileService.existsByUserId(userId)).willReturn(true);
            given(consentService.getLatestConsents(userId)).willReturn(new UserConsents(List.of()));

            LoginResponse response = accountFacade.login(kakaoRequest);

            assertThat(response.accessToken()).isEqualTo("access-jwt");
            assertThat(response.refreshToken()).isEqualTo("refresh-opaque");
            assertThat(response.accessTokenExpiresIn()).isEqualTo(900L);
            assertThat(response.user().id()).isEqualTo(userId);
            assertThat(response.hasProfile()).isTrue();
            assertThat(response.consentRequired()).isTrue();
            verify(accountService, never()).saveAppleToken(any(), any());
        }

        @Test
        @DisplayName("현재 버전에 동의했으면 재동의가 필요하지 않다")
        void noConsentRequiredWhenAgreedToCurrentVersion() {
            given(accountService.verifyOAuth(AuthProvider.KAKAO, "token")).willReturn(kakaoIdentity);
            given(appConfigService.getCurrentConfig()).willReturn(appConfig);
            given(accountService.loginOrRegister(AuthProvider.KAKAO, kakaoIdentity, null, appConfig))
                    .willReturn(new RegisteredUser(socialUser(AuthProvider.KAKAO, "kakao-123"), false));
            given(accountService.exchangeAppleToken(AuthProvider.KAKAO, null)).willReturn(Optional.empty());
            given(tokenService.issue(userId)).willReturn(new AuthToken("access-jwt", "refresh-opaque", 900L));
            given(profileService.existsByUserId(userId)).willReturn(false);
            given(consentService.getLatestConsents(userId))
                    .willReturn(new UserConsents(
                            List.of(new UserConsent(userId, ConsentType.TERMS, true, ConsentFixture.VERSION))));

            LoginResponse response = accountFacade.login(kakaoRequest);

            assertThat(response.hasProfile()).isFalse();
            assertThat(response.consentRequired()).isFalse();
        }

        @Test
        @DisplayName("애플 코드 교환에 성공하면 애플 토큰을 저장한다")
        void savesAppleTokenWhenExchangeSucceeds() {
            LoginRequest appleRequest = new LoginRequest("apple", "identity-token", "auth-code", null);
            SocialIdentity appleIdentity = new SocialIdentity("apple-123", "user@privaterelay.appleid.com");
            given(accountService.verifyOAuth(AuthProvider.APPLE, "identity-token"))
                    .willReturn(appleIdentity);
            given(appConfigService.getCurrentConfig()).willReturn(appConfig);
            given(accountService.loginOrRegister(AuthProvider.APPLE, appleIdentity, null, appConfig))
                    .willReturn(new RegisteredUser(socialUser(AuthProvider.APPLE, "apple-123"), false));
            given(accountService.exchangeAppleToken(AuthProvider.APPLE, "auth-code"))
                    .willReturn(Optional.of("apple-refresh"));
            given(tokenService.issue(userId)).willReturn(new AuthToken("access-jwt", "refresh-opaque", 900L));
            given(profileService.existsByUserId(userId)).willReturn(true);
            given(consentService.getLatestConsents(userId)).willReturn(new UserConsents(List.of()));

            accountFacade.login(appleRequest);

            verify(accountService).saveAppleToken(userId, "apple-refresh");
        }

        @Test
        @DisplayName("동의가 없어 가입이 막히면 애플 코드를 교환하지 않는다")
        void skipsAppleExchangeWhenSignupBlocked() {
            LoginRequest appleRequest = new LoginRequest("apple", "identity-token", "auth-code", null);
            SocialIdentity appleIdentity = new SocialIdentity("apple-123", "user@privaterelay.appleid.com");
            given(accountService.verifyOAuth(AuthProvider.APPLE, "identity-token"))
                    .willReturn(appleIdentity);
            given(appConfigService.getCurrentConfig()).willReturn(appConfig);
            given(accountService.loginOrRegister(AuthProvider.APPLE, appleIdentity, null, appConfig))
                    .willThrow(new FitsetClientErrorException(ClientErrorCode.CONSENT_REQUIRED));

            assertThatThrownBy(() -> accountFacade.login(appleRequest))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.CONSENT_REQUIRED);
            verify(accountService, never()).exchangeAppleToken(any(), any());
            verify(tokenService, never()).issue(any());
        }
    }

    @Nested
    @DisplayName("탈퇴할 때")
    class Withdraw {

        @Test
        @DisplayName("계정을 삭제한 뒤에 외부 계정 연결을 끊는다")
        void deletesAccountThenUnlinksExternalAccount() {
            WithdrawnExternalAccount externalAccount = new WithdrawnExternalAccount("kakao-123", null);
            given(accountService.deleteAccount(userId)).willReturn(externalAccount);

            accountFacade.withdraw(userId);

            InOrder order = inOrder(accountService);
            order.verify(accountService).deleteAccount(userId);
            order.verify(accountService).unlinkExternalAccount(externalAccount);
        }
    }
}
