package com.fitset.core.auth.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.fitset.core.app.domain.AppConfig;
import com.fitset.core.app.service.AppConfigService;
import com.fitset.core.auth.domain.AuthProvider;
import com.fitset.core.auth.domain.AuthToken;
import com.fitset.core.auth.domain.ConsentType;
import com.fitset.core.auth.domain.RegisteredUser;
import com.fitset.core.auth.domain.SocialUser;
import com.fitset.core.auth.domain.UserConsent;
import com.fitset.core.auth.domain.UserConsents;
import com.fitset.core.auth.dto.LoginRequest;
import com.fitset.core.auth.dto.LoginResponse;
import com.fitset.core.auth.service.AccountService;
import com.fitset.core.auth.service.ConsentService;
import com.fitset.core.auth.service.TokenService;
import com.fitset.core.user.service.ProfileService;
import com.fitset.fixture.auth.ConsentFixture;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
    private final LoginRequest request = new LoginRequest("kakao", "token", null, null);

    @BeforeEach
    void setUp() {
        SocialUser user = new SocialUser(AuthProvider.KAKAO, "kakao-123", "user@example.com");
        ReflectionTestUtils.setField(user, "id", userId);
        given(appConfigService.getCurrentConfig()).willReturn(appConfig);
        given(accountService.login(request, appConfig)).willReturn(new RegisteredUser(user, false));
        given(tokenService.issue(userId)).willReturn(new AuthToken("access-jwt", "refresh-opaque", 900L));
    }

    @Nested
    @DisplayName("로그인할 때")
    class Login {

        @Test
        @DisplayName("토큰과 사용자 정보와 프로필 보유 여부를 함께 돌려준다")
        void combinesTokenUserAndHasProfile() {
            given(profileService.existsByUserId(userId)).willReturn(true);
            given(consentService.getLatestConsents(userId)).willReturn(new UserConsents(List.of()));

            LoginResponse response = accountFacade.login(request);

            assertThat(response.accessToken()).isEqualTo("access-jwt");
            assertThat(response.refreshToken()).isEqualTo("refresh-opaque");
            assertThat(response.accessTokenExpiresIn()).isEqualTo(900L);
            assertThat(response.user().id()).isEqualTo(userId);
            assertThat(response.hasProfile()).isTrue();
            assertThat(response.consentRequired()).isTrue();
        }

        @Test
        @DisplayName("현재 버전에 동의했으면 재동의가 필요하지 않다")
        void noConsentRequiredWhenAgreedToCurrentVersion() {
            given(profileService.existsByUserId(userId)).willReturn(false);
            given(consentService.getLatestConsents(userId))
                    .willReturn(new UserConsents(
                            List.of(new UserConsent(userId, ConsentType.TERMS, true, ConsentFixture.VERSION))));

            LoginResponse response = accountFacade.login(request);

            assertThat(response.hasProfile()).isFalse();
            assertThat(response.consentRequired()).isFalse();
        }
    }
}
