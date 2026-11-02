package com.fitset.global.infra.oauth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.fitset.domain.auth.account.AuthProvider;
import com.fitset.domain.auth.account.SocialIdentity;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;
import com.fitset.global.error.FitsetErrorResponseException;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("소셜 신원 검증기")
class SocialIdentityVerifierTest {

    @Mock
    OAuthTokenVerifier kakaoVerifier;

    SocialIdentityVerifier socialIdentityVerifier;

    @Nested
    @DisplayName("공급자에 맞는 검증기를 고를 때")
    class Verify {

        @Test
        @DisplayName("지원하는 공급자면 검증기가 돌려준 사용자를 반환한다")
        void returnsIdentityFromVerifierWhenSupported() {
            // given
            socialIdentityVerifier = new SocialIdentityVerifier(List.of(kakaoVerifier));
            given(kakaoVerifier.supports(AuthProvider.KAKAO)).willReturn(true);
            given(kakaoVerifier.verify("token")).willReturn(new SocialIdentity("kakao-123", "user@example.com"));

            // when
            SocialIdentity socialIdentity = socialIdentityVerifier.verify(AuthProvider.KAKAO, "token");

            // then
            assertThat(socialIdentity.providerUserId()).isEqualTo("kakao-123");
        }

        @Test
        @DisplayName("지원하는 검증기가 없으면 AUTH_PROVIDER_UNSUPPORTED 예외가 발생한다")
        void providerUnsupportedWhenNoVerifier() {
            // given
            socialIdentityVerifier = new SocialIdentityVerifier(List.of(kakaoVerifier));
            given(kakaoVerifier.supports(AuthProvider.GOOGLE)).willReturn(false);

            // when & then
            assertThatThrownBy(() -> socialIdentityVerifier.verify(AuthProvider.GOOGLE, "token"))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.AUTH_PROVIDER_UNSUPPORTED);
        }
    }
}
