package com.fitset.core.infra.oauth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.fitset.core.domain.auth.account.AuthProvider;
import com.fitset.core.domain.auth.account.SocialIdentity;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SocialIdentityVerifierTest {

    @Mock
    OAuthTokenVerifier kakaoVerifier;

    SocialIdentityVerifier socialIdentityVerifier;

    @Nested
    class 공급자에_맞는_검증기를_골라_사용자를_알아낸다 {

        @Test
        void 지원하는_공급자면_검증기가_돌려준_사용자를_반환한다() {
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
        void 지원하는_검증기가_없으면_AUTH_PROVIDER_UNSUPPORTED_예외() {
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
