package com.fitset.core.infra.oauth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.never;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fitset.core.domain.auth.account.AuthProvider;
import com.fitset.core.domain.common.exception.custom.FitsetInitializationException;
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
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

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
                new OAuthProperties.Apple("https://appleid.test/keys", List.of(CLIENT_ID),
                        TOKEN_URI, REVOKE_URI, TEAM_ID, KEY_ID, privateKey));
        return new AppleTokenClient(properties, builder.build(), environment);
    }

    private static Map<String, String> formOf(org.springframework.http.client.ClientHttpRequest request) {
        String body = ((MockClientHttpRequest) request).getBodyAsString();
        return UriComponentsBuilder.fromUriString("?" + body).build().getQueryParams().toSingleValueMap();
    }

    private static Claims clientSecretOf(Map<String, String> form) {
        return Jwts.parser().verifyWith(KEY_PAIR.getPublic()).build()
                .parseSignedClaims(form.get("client_secret")).getPayload();
    }

    @Nested
    class 로그인_때_받은_authorization_code_를_refresh_token_으로_바꾼다 {

        @Test
        void 번들_id_와_ES256_client_secret_으로_교환을_요청하고_refresh_token_을_돌려준다() {
            // given
            server.expect(requestTo(TOKEN_URI))
                    .andExpect(method(HttpMethod.POST))
                    .andExpect(content().contentType(MediaType.APPLICATION_FORM_URLENCODED))
                    .andExpect(request -> {
                        Map<String, String> form = formOf(request);
                        assertThat(form).containsEntry("client_id", CLIENT_ID)
                                .containsEntry("code", "auth-code")
                                .containsEntry("grant_type", "authorization_code");
                        Claims claims = clientSecretOf(form);
                        assertThat(claims.getIssuer()).isEqualTo(TEAM_ID);
                        assertThat(claims.getSubject()).isEqualTo(CLIENT_ID);
                        assertThat(claims.getAudience()).containsExactly("https://appleid.apple.com");
                    })
                    .andRespond(withSuccess("{\"access_token\":\"a\",\"refresh_token\":\"apple-refresh\"}",
                            MediaType.APPLICATION_JSON));

            // when
            Optional<String> refreshToken = client(PRIVATE_KEY_PEM, new MockEnvironment())
                    .exchange(AuthProvider.APPLE, "auth-code");

            // then
            assertThat(refreshToken).contains("apple-refresh");
            server.verify();
        }

        @Test
        void 애플이_실패로_답하면_비어_있고_예외는_던지지_않는다() {
            server.expect(requestTo(TOKEN_URI)).andRespond(withBadRequest());

            assertThat(client(PRIVATE_KEY_PEM, new MockEnvironment()).exchange(AuthProvider.APPLE, "auth-code"))
                    .isEmpty();
        }

        @Test
        void 애플_로그인이_아니거나_코드가_없으면_요청하지_않는다() {
            server.expect(never(), requestTo(TOKEN_URI));
            AppleTokenClient client = client(PRIVATE_KEY_PEM, new MockEnvironment());

            assertThat(client.exchange(AuthProvider.KAKAO, "auth-code")).isEmpty();
            assertThat(client.exchange(AuthProvider.APPLE, " ")).isEmpty();
            server.verify();
        }

        @Test
        void 키가_없으면_요청하지_않는다() {
            server.expect(never(), requestTo(TOKEN_URI));

            assertThat(client(null, new MockEnvironment()).exchange(AuthProvider.APPLE, "auth-code")).isEmpty();
            server.verify();
        }
    }

    @Nested
    class 탈퇴한_사용자의_애플_refresh_token_을_revoke_한다 {

        @Test
        void refresh_token_힌트와_client_secret_으로_revoke_를_요청한다() {
            // given
            server.expect(requestTo(REVOKE_URI))
                    .andExpect(method(HttpMethod.POST))
                    .andExpect(request -> {
                        Map<String, String> form = formOf(request);
                        assertThat(form).containsEntry("client_id", CLIENT_ID)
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
        void 애플이_실패로_답해도_예외를_던지지_않는다() {
            server.expect(requestTo(REVOKE_URI)).andRespond(withBadRequest());

            assertThatCode(() -> client(PRIVATE_KEY_PEM, new MockEnvironment()).revoke("apple-refresh"))
                    .doesNotThrowAnyException();
        }

        @Test
        void 키가_없으면_요청하지_않는다() {
            server.expect(never(), requestTo(REVOKE_URI));

            client(null, new MockEnvironment()).revoke("apple-refresh");

            server.verify();
        }
    }

    @Nested
    class dev_prod_에서는_키_없이_기동할_수_없다 {

        @Test
        void 개인키가_비면_예외() {
            MockEnvironment environment = new MockEnvironment();
            environment.setActiveProfiles("dev");

            assertThatThrownBy(() -> client(" ", environment))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("애플 Sign in with Apple 키(team-id·key-id·private-key)가 입력되지 않았습니다");
        }

        @Test
        void 개인키가_PKCS8_EC_키가_아니면_예외() {
            assertThatThrownBy(() -> client("-----BEGIN PRIVATE KEY-----\nbm90LWEta2V5\n-----END PRIVATE KEY-----",
                    new MockEnvironment()))
                    .isInstanceOf(IllegalStateException.class);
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
                + new String(Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.UTF_8)).encode(pkcs8),
                StandardCharsets.UTF_8)
                + "\n-----END PRIVATE KEY-----";
    }
}
