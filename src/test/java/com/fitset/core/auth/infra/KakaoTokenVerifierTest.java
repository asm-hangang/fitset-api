package com.fitset.core.auth.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withUnauthorizedRequest;

import com.fitset.core.auth.domain.SocialIdentity;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.FitsetServerErrorException;
import com.fitset.global.exception.code.ServerErrorCode;
import java.net.SocketTimeoutException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

@DisplayName("Kakao 토큰 검증기")
class KakaoTokenVerifierTest {

    private static final String USER_INFO_URI = "https://kapi.kakao.com/v2/user/me";

    private RestClient.Builder builder;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
    }

    private KakaoTokenVerifier verifier() {
        OAuthProperties properties = new OAuthProperties(
                new OAuthProperties.Kakao(USER_INFO_URI, "https://kapi.kakao.com/v1/user/unlink", null),
                new OAuthProperties.Google("https://oauth2.test/certs", "fitset-client"),
                new OAuthProperties.Apple(
                        "https://appleid.test/keys",
                        List.of(),
                        "https://appleid.test/token",
                        "https://appleid.test/revoke",
                        null,
                        null,
                        null));
        return new KakaoTokenVerifier(properties, builder.build());
    }

    @Nested
    @DisplayName("사용자 정보로 사용자를 알아낼 때")
    class Verify {

        @Test
        @DisplayName("이메일이 있으면 카카오 이메일을 쓴다")
        void usesKakaoEmailWhenPresent() {
            // given
            server.expect(requestTo(USER_INFO_URI))
                    .andRespond(withSuccess(
                            "{\"id\":123,\"kakao_account\":{\"email\":\"user@kakao.com\"}}",
                            MediaType.APPLICATION_JSON));

            // when
            SocialIdentity identity = verifier().verify("token");

            // then
            assertThat(identity.providerUserId()).isEqualTo("123");
            assertThat(identity.email()).isEqualTo("user@kakao.com");
        }

        @Test
        @DisplayName("이메일이 없으면 카카오 id 로 만든 대체 이메일을 쓴다")
        void usesFallbackEmailFromKakaoId() {
            // given
            server.expect(requestTo(USER_INFO_URI))
                    .andRespond(withSuccess(
                            "{\"id\":123,\"kakao_account\":{\"profile\":{\"nickname\":\"핏셋\"}}}",
                            MediaType.APPLICATION_JSON));

            // when
            SocialIdentity identity = verifier().verify("token");

            // then
            assertThat(identity.email()).isEqualTo("kakao_123@fitset.invalid");
        }

        @Test
        @DisplayName("카카오가 토큰을 거절하면 거절 응답을 원인으로 담는다")
        void wrapsRejectionAsCause() {
            // given
            server.expect(requestTo(USER_INFO_URI)).andRespond(withUnauthorizedRequest());

            // when & then
            assertThatThrownBy(() -> verifier().verify("token"))
                    .isInstanceOf(FitsetClientErrorException.class)
                    .hasCauseInstanceOf(HttpClientErrorException.Unauthorized.class);
        }
    }

    @Nested
    @DisplayName("카카오 서버가 장애이면")
    class WhenKakaoUnavailable {

        @Test
        @DisplayName("카카오가 5xx 로 응답하면 AUTH_PROVIDER_UNAVAILABLE 예외가 발생한다")
        void providerUnavailableOn5xx() {
            // given
            server.expect(requestTo(USER_INFO_URI)).andRespond(withServerError());

            // when & then
            assertThatThrownBy(() -> verifier().verify("token"))
                    .isInstanceOf(FitsetServerErrorException.class)
                    .extracting("errorCode")
                    .isEqualTo(ServerErrorCode.AUTH_PROVIDER_UNAVAILABLE);
        }

        @Test
        @DisplayName("카카오 응답이 시간 초과되면 AUTH_PROVIDER_UNAVAILABLE 예외가 발생한다")
        void providerUnavailableOnTimeout() {
            // given
            server.expect(requestTo(USER_INFO_URI)).andRespond(withException(new SocketTimeoutException()));

            // when & then
            assertThatThrownBy(() -> verifier().verify("token"))
                    .isInstanceOf(FitsetServerErrorException.class)
                    .extracting("errorCode")
                    .isEqualTo(ServerErrorCode.AUTH_PROVIDER_UNAVAILABLE);
        }
    }
}
