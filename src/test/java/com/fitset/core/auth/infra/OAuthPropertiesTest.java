package com.fitset.core.auth.infra;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.global.exception.FitsetInitializationException;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("OAuth 설정값")
class OAuthPropertiesTest {

    private static final String KAKAO_USER_INFO_URI = "https://kapi.kakao.com/v2/user/me";
    private static final String KAKAO_UNLINK_URI = "https://kapi.kakao.com/v1/user/unlink";
    private static final String GOOGLE_CERTS_URI = "https://www.googleapis.com/oauth2/v3/certs";
    private static final String APPLE_CERTS_URI = "https://appleid.apple.com/auth/keys";

    private static final OAuthProperties.Kakao KAKAO =
            new OAuthProperties.Kakao(KAKAO_USER_INFO_URI, KAKAO_UNLINK_URI, null);
    private static final OAuthProperties.Google GOOGLE = new OAuthProperties.Google(GOOGLE_CERTS_URI, null);
    private static final OAuthProperties.Apple APPLE = new OAuthProperties.Apple(
            APPLE_CERTS_URI, null, "https://appleid.test/token", "https://appleid.test/revoke", null, null, null);

    @Nested
    @DisplayName("OAuth 구성을 검증할 때")
    class Validation {

        @Test
        @DisplayName("카카오 설정이 통째로 없으면 예외가 발생한다")
        void throwsWhenKakaoMissing() {
            assertThatThrownBy(() -> new OAuthProperties(null, GOOGLE, APPLE))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("카카오 OAuth 구성 요소들이 입력되지 않았습니다");
        }

        @Test
        @DisplayName("카카오 userInfoUri 가 비면 예외가 발생한다")
        void throwsWhenKakaoUserInfoUriBlank() {
            assertThatThrownBy(() -> new OAuthProperties.Kakao(" ", KAKAO_UNLINK_URI, null))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("카카오 OAuth 구성 요소들이 입력되지 않았습니다");
        }

        @Test
        @DisplayName("카카오 unlinkUri 가 비면 예외가 발생한다")
        void throwsWhenKakaoUnlinkUriBlank() {
            assertThatThrownBy(() -> new OAuthProperties.Kakao(KAKAO_USER_INFO_URI, " ", null))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("카카오 OAuth 구성 요소들이 입력되지 않았습니다");
        }

        @Test
        @DisplayName("구글 설정이 통째로 없으면 예외가 발생한다")
        void throwsWhenGoogleMissing() {
            assertThatThrownBy(() -> new OAuthProperties(KAKAO, null, APPLE))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("구글 OAuth 구성 요소들이 입력되지 않았습니다");
        }

        @Test
        @DisplayName("구글 certsUri 가 비면 예외가 발생한다")
        void throwsWhenGoogleCertsUriBlank() {
            assertThatThrownBy(() -> new OAuthProperties.Google(null, "client-id"))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("구글 OAuth 구성 요소들이 입력되지 않았습니다");
        }

        @Test
        @DisplayName("애플 설정이 통째로 없으면 예외가 발생한다")
        void throwsWhenAppleMissing() {
            assertThatThrownBy(() -> new OAuthProperties(KAKAO, GOOGLE, null))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("애플 OAuth 구성 요소들이 입력되지 않았습니다");
        }

        @Test
        @DisplayName("애플 certsUri 가 비면 예외가 발생한다")
        void throwsWhenAppleCertsUriBlank() {
            assertThatThrownBy(() -> new OAuthProperties.Apple(
                            " ",
                            List.of("com.fitset.app"),
                            "https://appleid.test/token",
                            "https://appleid.test/revoke",
                            null,
                            null,
                            null))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("애플 OAuth 구성 요소들이 입력되지 않았습니다");
        }
    }

    @Nested
    @DisplayName("clientId 를 주입하지 않을 때")
    class OptionalClientId {

        // 미설정 시 id token 의 aud 검증을 생략한다.
        @Test
        @DisplayName("구글 clientId 와 애플 clientIds 가 없어도 기동한다")
        void startsWithoutGoogleAndAppleClientIds() {
            assertThatCode(() -> new OAuthProperties(KAKAO, GOOGLE, APPLE)).doesNotThrowAnyException();
        }
    }
}
