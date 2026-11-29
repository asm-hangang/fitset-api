package com.fitset.core.auth.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.never;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fitset.core.auth.domain.AuthProvider;
import com.fitset.global.exception.FitsetInitializationException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.spec.ECGenParameterSpec;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

@DisplayName("Apple 토큰 클라이언트")
class AppleTokenClientTest {

    private static final String TOKEN_URI = "https://appleid.test/auth/token";
    private static final String REVOKE_URI = "https://appleid.test/auth/revoke";
    private static final String CLIENT_ID = "com.teamhangang.fitset";
    private static final String TEAM_ID = "TEAM123456";
    private static final String KEY_ID = "KEY1234567";
    private static final KeyPair KEY_PAIR = generateKeyPair();
    private static final String PRIVATE_KEY_PEM = toPem(KEY_PAIR.getPrivate().getEncoded());

    private RestClient.Builder builder;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
    }

    private AppleTokenClient client(String privateKey, MockEnvironment environment) {
        OAuthProperties properties = new OAuthProperties(
                new OAuthProperties.Kakao("https://kapi.test/me", "https://kapi.test/unlink", null),
                new OAuthProperties.Google("https://oauth2.test/certs", "fitset-client"),
                new OAuthProperties.Apple(
                        "https://appleid.test/keys",
                        List.of(CLIENT_ID),
                        TOKEN_URI,
                        REVOKE_URI,
                        TEAM_ID,
                        KEY_ID,
                        privateKey));
        return new AppleTokenClient(properties, builder.build(), environment);
    }

    private static Map<String, String> formOf(org.springframework.http.client.ClientHttpRequest request) {
        String body = ((MockClientHttpRequest) request).getBodyAsString();
        return UriComponentsBuilder.fromUriString("?" + body)
                .build()
                .getQueryParams()
                .toSingleValueMap();
    }

    private static Claims clientSecretOf(Map<String, String> form) {
        return Jwts.parser()
                .verifyWith(KEY_PAIR.getPublic())
                .build()
                .parseSignedClaims(form.get("client_secret"))
                .getPayload();
    }

    @Nested
    @DisplayName("authorization code 를 refresh token 으로 바꿀 때")
    class ExchangeCode {

        @Test
        @DisplayName("번들 id 와 ES256 client secret 으로 교환을 요청하고 refresh token 을 돌려준다")
        void requestsWithBundleIdAndClientSecretAndReturnsRefreshToken() {
            // given
            server.expect(requestTo(TOKEN_URI))
                    .andExpect(method(HttpMethod.POST))
                    .andExpect(content().contentType(MediaType.APPLICATION_FORM_URLENCODED))
                    .andExpect(request -> {
                        Map<String, String> form = formOf(request);
                        assertThat(form)
                                .containsEntry("client_id", CLIENT_ID)
                                .containsEntry("code", "auth-code")
                                .containsEntry("grant_type", "authorization_code");
                        Claims claims = clientSecretOf(form);
                        assertThat(claims.getIssuer()).isEqualTo(TEAM_ID);
                        assertThat(claims.getSubject()).isEqualTo(CLIENT_ID);
                        assertThat(claims.getAudience()).containsExactly("https://appleid.apple.com");
                    })
                    .andRespond(withSuccess(
                            "{\"access_token\":\"a\",\"refresh_token\":\"apple-refresh\"}",
                            MediaType.APPLICATION_JSON));

            // when
            Optional<String> refreshToken =
                    client(PRIVATE_KEY_PEM, new MockEnvironment()).exchange(AuthProvider.APPLE, "auth-code");

            // then
            assertThat(refreshToken).contains("apple-refresh");
            server.verify();
        }

        @Test
        @DisplayName("애플이 실패로 답하면 비어 있고 예외는 던지지 않는다")
        void returnsEmptyWithoutThrowingOnAppleFailure() {
            server.expect(requestTo(TOKEN_URI)).andRespond(withBadRequest());

            assertThat(client(PRIVATE_KEY_PEM, new MockEnvironment()).exchange(AuthProvider.APPLE, "auth-code"))
                    .isEmpty();
        }

        @Test
        @DisplayName("애플 로그인이 아니거나 코드가 없으면 요청하지 않는다")
        void skipsWhenNotAppleOrNoCode() {
            server.expect(never(), requestTo(TOKEN_URI));
            AppleTokenClient client = client(PRIVATE_KEY_PEM, new MockEnvironment());

            assertThat(client.exchange(AuthProvider.KAKAO, "auth-code")).isEmpty();
            assertThat(client.exchange(AuthProvider.APPLE, " ")).isEmpty();
            server.verify();
        }

        @Test
        @DisplayName("키가 없으면 요청하지 않는다")
        void skipsWithoutKey() {
            server.expect(never(), requestTo(TOKEN_URI));

            assertThat(client(null, new MockEnvironment()).exchange(AuthProvider.APPLE, "auth-code"))
                    .isEmpty();
            server.verify();
        }
    }

    @Nested
    @DisplayName("refresh token 을 revoke 할 때")
    class RevokeToken {

        @Test
        @DisplayName("refresh token 힌트와 client secret 으로 revoke 를 요청한다")
        void requestsRevokeWithTokenHintAndClientSecret() {
            // given
            server.expect(requestTo(REVOKE_URI))
                    .andExpect(method(HttpMethod.POST))
                    .andExpect(request -> {
                        Map<String, String> form = formOf(request);
                        assertThat(form)
                                .containsEntry("client_id", CLIENT_ID)
                                .containsEntry("token", "apple-refresh")
                                .containsEntry("token_type_hint", "refresh_token");
                        assertThat(clientSecretOf(form).getIssuer()).isEqualTo(TEAM_ID);
                    })
                    .andRespond(withSuccess());

            // when
            client(PRIVATE_KEY_PEM, new MockEnvironment()).revoke("apple-refresh");

            // then
            server.verify();
        }

        @Test
        @DisplayName("애플이 실패로 답해도 예외를 던지지 않는다")
        void doesNotThrowOnAppleFailure() {
            server.expect(requestTo(REVOKE_URI)).andRespond(withBadRequest());

            assertThatCode(() -> client(PRIVATE_KEY_PEM, new MockEnvironment()).revoke("apple-refresh"))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("키가 없으면 요청하지 않는다")
        void skipsWithoutKey() {
            server.expect(never(), requestTo(REVOKE_URI));

            client(null, new MockEnvironment()).revoke("apple-refresh");

            server.verify();
        }
    }

    @Nested
    @DisplayName("dev·prod 에서 기동할 때")
    class Startup {

        @Test
        @DisplayName("개인키가 비면 예외가 발생한다")
        void throwsWhenPrivateKeyBlank() {
            MockEnvironment environment = new MockEnvironment();
            environment.setActiveProfiles("dev");

            assertThatThrownBy(() -> client(" ", environment))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("애플 Sign in with Apple 키(team-id·key-id·private-key)가 입력되지 않았습니다");
        }

        @Test
        @DisplayName("개인키가 PKCS8 EC 키가 아니면 예외가 발생한다")
        void throwsWhenPrivateKeyNotPkcs8Ec() {
            assertThatThrownBy(() -> client(
                            "-----BEGIN PRIVATE KEY-----\nbm90LWEta2V5\n-----END PRIVATE KEY-----",
                            new MockEnvironment()))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("애플 Sign in with Apple 개인키(PKCS#8 PEM) 로딩에 실패했습니다");
        }
    }

    private static KeyPair generateKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
            generator.initialize(new ECGenParameterSpec("secp256r1"));
            return generator.generateKeyPair();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String toPem(byte[] pkcs8) {
        return "-----BEGIN PRIVATE KEY-----\n"
                + new String(
                        Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.UTF_8))
                                .encode(pkcs8),
                        StandardCharsets.UTF_8)
                + "\n-----END PRIVATE KEY-----";
    }
}
