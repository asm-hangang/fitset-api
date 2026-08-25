package com.fitset.auth.social;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.user.domain.AuthProvider;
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
class SocialUserVerifierTest {

    @Mock
    OAuthTokenVerifier kakaoVerifier;

    SocialUserVerifier socialUserVerifier;

    @Nested
    class 공급자에_맞는_검증기를_골라_사용자를_알아낸다 {

        @Test
        void 지원하는_공급자면_검증기가_돌려준_사용자를_반환한다() {
            // given
            socialUserVerifier = new SocialUserVerifier(List.of(kakaoVerifier));
            given(kakaoVerifier.supports(AuthProvider.KAKAO)).willReturn(true);
            given(kakaoVerifier.verify("token")).willReturn(new SocialUser("kakao-123", "user@example.com"));

            // when
            SocialUser socialUser = socialUserVerifier.verify(AuthProvider.KAKAO, "token");

            // then
            assertThat(socialUser.providerUserId()).isEqualTo("kakao-123");
        }

        @Test
        void 지원하는_검증기가_없으면_AUTH_PROVIDER_UNSUPPORTED_예외() {
            // given
            socialUserVerifier = new SocialUserVerifier(List.of(kakaoVerifier));
            given(kakaoVerifier.supports(AuthProvider.GOOGLE)).willReturn(false);

            // when & then
            assertThatThrownBy(() -> socialUserVerifier.verify(AuthProvider.GOOGLE, "token"))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.AUTH_PROVIDER_UNSUPPORTED);
        }
    }
}
