package com.fitset.core.infra.oauth;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.common.exception.custom.FitsetInitializationException;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class OAuthPropertiesTest {

    private static final String KAKAO_USER_INFO_URI = "https://kapi.kakao.com/v2/user/me";
    private static final String KAKAO_UNLINK_URI = "https://kapi.kakao.com/v1/user/unlink";
    private static final String GOOGLE_CERTS_URI = "https://www.googleapis.com/oauth2/v3/certs";
    private static final String APPLE_CERTS_URI = "https://appleid.apple.com/auth/keys";

    private static final OAuthProperties.Kakao KAKAO = new OAuthProperties.Kakao(KAKAO_USER_INFO_URI, KAKAO_UNLINK_URI, null);
    private static final OAuthProperties.Google GOOGLE = new OAuthProperties.Google(GOOGLE_CERTS_URI, null);
    private static final OAuthProperties.Apple APPLE = new OAuthProperties.Apple(APPLE_CERTS_URI, null, "https://appleid.test/token", "https://appleid.test/revoke", null, null, null);

    @Nested
    class OAuth_구성이_비면_기동을_막는다 {

        @Test
        void 카카오_설정이_통째로_없으면_예외() {
            assertThatThrownBy(() -> new OAuthProperties(null, GOOGLE, APPLE))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("카카오 OAuth 구성 요소들이 입력되지 않았습니다");
        }

        @Test
        void 카카오_userInfoUri_가_비면_예외() {
            assertThatThrownBy(() -> new OAuthProperties.Kakao(" ", KAKAO_UNLINK_URI, null))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("카카오 OAuth 구성 요소들이 입력되지 않았습니다");
        }

        @Test
        void 카카오_unlinkUri_가_비면_예외() {
            assertThatThrownBy(() -> new OAuthProperties.Kakao(KAKAO_USER_INFO_URI, " ", null))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("카카오 OAuth 구성 요소들이 입력되지 않았습니다");
        }

        @Test
        void 구글_설정이_통째로_없으면_예외() {
            assertThatThrownBy(() -> new OAuthProperties(KAKAO, null, APPLE))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("구글 OAuth 구성 요소들이 입력되지 않았습니다");
        }

        @Test
        void 구글_certsUri_가_비면_예외() {
            assertThatThrownBy(() -> new OAuthProperties.Google(null, "client-id"))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("구글 OAuth 구성 요소들이 입력되지 않았습니다");
        }

        @Test
        void 애플_설정이_통째로_없으면_예외() {
            assertThatThrownBy(() -> new OAuthProperties(KAKAO, GOOGLE, null))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("애플 OAuth 구성 요소들이 입력되지 않았습니다");
        }

        @Test
        void 애플_certsUri_가_비면_예외() {
            assertThatThrownBy(() -> new OAuthProperties.Apple(" ", List.of("com.fitset.app"), "https://appleid.test/token", "https://appleid.test/revoke", null, null, null))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("애플 OAuth 구성 요소들이 입력되지 않았습니다");
        }
    }

    @Nested
    class clientId_는_주입하지_않아도_된다 {

        // 미설정 시 id token 의 aud 검증을 생략한다.
        @Test
        void 구글_clientId_와_애플_clientIds_가_없어도_기동한다() {
            assertThatCode(() -> new OAuthProperties(KAKAO, GOOGLE, APPLE))
                    .doesNotThrowAnyException();
        }
    }
}
