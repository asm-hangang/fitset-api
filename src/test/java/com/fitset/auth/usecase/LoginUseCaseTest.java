package com.fitset.auth.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset._common.exception.custom.FitsetErrorResponseException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.auth.client.SocialIdentityVerifier;
import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.AuthToken;
import com.fitset.auth.domain.ConsentProperties;
import com.fitset.auth.domain.SocialIdentity;
import com.fitset.auth.domain.SocialUser;
import com.fitset.auth.repository.UserConsentRepository;
import com.fitset.auth.repository.UserRepository;
import com.fitset.auth.service.AuthTokenService;
import com.fitset.auth.service.ConsentService;
import com.fitset.fixture.auth.ConsentFixture;
import com.fitset.user.repository.UserProfileRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LoginUseCaseTest {

    @Mock SocialIdentityVerifier socialIdentityVerifier;
    @Mock UserRepository userRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock UserConsentRepository userConsentRepository;
    @Mock AuthTokenService authTokenService;
    @Mock ConsentService consentService;

    LoginUseCase loginUseCase;

    private final UUID userId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        loginUseCase = new LoginUseCase(socialIdentityVerifier, userRepository, userProfileRepository,
                userConsentRepository, authTokenService, consentService, new ConsentProperties(ConsentFixture.VERSION));
        given(socialIdentityVerifier.verify(AuthProvider.KAKAO, "token"))
                .willReturn(new SocialIdentity("kakao-123", "user@example.com"));
        given(authTokenService.issue(userId)).willReturn(new AuthToken("access-jwt", "refresh-opaque", 900L));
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

            assertThatThrownBy(() -> loginUseCase.execute(new LoginUseCase.Input("kakao", "token", null)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.CONSENT_REQUIRED);
            verify(userRepository, never()).save(any());
        }

        @Test
        void 동의가_있으면_가입시키고_동의를_기록하고_신규로_표시한다() {
            처음_보는_사용자다();

            LoginUseCase.Output output =
                    loginUseCase.execute(new LoginUseCase.Input("kakao", "token", ConsentFixture.allAgreed()));

            assertThat(output.isNewUser()).isTrue();
            assertThat(output.user().id()).isEqualTo(userId);
            assertThat(output.user().email()).isEqualTo("user@example.com");
            assertThat(output.accessToken()).isEqualTo("access-jwt");
            assertThat(output.refreshToken()).isEqualTo("refresh-opaque");
            assertThat(output.accessTokenExpiresIn()).isEqualTo(900L);
            verify(consentService).record(userId, ConsentFixture.allAgreed());
        }
    }

    @Nested
    class 이미_가입한_계정은_그대로_로그인한다 {

        @Test
        void 동의_없이도_로그인되고_신규로_표시하지_않는다() {
            가입된_사용자가_있다();

            LoginUseCase.Output output = loginUseCase.execute(new LoginUseCase.Input("kakao", "token", null));

            assertThat(output.isNewUser()).isFalse();
            verify(userRepository, never()).save(any());
            verify(consentService, never()).record(any(), any());
        }

        @Test
        void 프로필_보유_여부를_함께_알려준다() {
            가입된_사용자가_있다();
            given(userProfileRepository.existsByUserId(userId)).willReturn(true);

            assertThat(loginUseCase.execute(new LoginUseCase.Input("kakao", "token", null)).hasProfile()).isTrue();
        }

        @Test
        void 현재_버전에_동의한_기록이_없으면_재동의가_필요하다고_알려준다() {
            가입된_사용자가_있다();
            given(userConsentRepository.existsByUserIdAndVersion(userId, ConsentFixture.VERSION)).willReturn(false);

            assertThat(loginUseCase.execute(new LoginUseCase.Input("kakao", "token", null)).consentRequired()).isTrue();
        }

        @Test
        void 현재_버전에_동의했으면_재동의가_필요하지_않다() {
            가입된_사용자가_있다();
            given(userConsentRepository.existsByUserIdAndVersion(userId, ConsentFixture.VERSION)).willReturn(true);

            assertThat(loginUseCase.execute(new LoginUseCase.Input("kakao", "token", null)).consentRequired()).isFalse();
        }
    }
}
