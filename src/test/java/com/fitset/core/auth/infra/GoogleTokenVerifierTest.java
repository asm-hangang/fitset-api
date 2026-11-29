package com.fitset.core.auth.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fitset.core.auth.domain.SocialIdentity;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.FitsetInitializationException;
import com.fitset.global.exception.FitsetServerErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import com.fitset.global.exception.code.ServerErrorCode;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import java.math.BigInteger;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

@DisplayName("Google 토큰 검증기")
class GoogleTokenVerifierTest {

    private static final String CERTS_URI = "https://oauth2.test/certs";
    private static final String CLIENT_ID = "fitset-client";
    private static final String KID = "test-kid";

    private static final KeyPair KEY_PAIR = generateKeyPair();

    private RestClient restClient;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(CERTS_URI)).andRespond(withSuccess(jwksJson(), MediaType.APPLICATION_JSON));
        restClient = builder.build();
    }

    private GoogleTokenVerifier verifier() {
        OAuthProperties properties = new OAuthProperties(
                new OAuthProperties.Kakao(
                        "https://kapi.kakao.com/v2/user/me", "https://kapi.kakao.com/v1/user/unlink", null),
                new OAuthProperties.Google(CERTS_URI, CLIENT_ID),
                new OAuthProperties.Apple(
                        "https://appleid.test/keys",
                        List.of(),
                        "https://appleid.test/token",
                        "https://appleid.test/revoke",
                        null,
                        null,
                        null));
        return new GoogleTokenVerifier(properties, restClient, new MockEnvironment());
    }

    @Nested
    @DisplayName("dev·prod 에서 기동할 때")
    class Startup {

        @Test
        @DisplayName("clientId 가 비면 예외가 발생한다")
        void throwsWhenClientIdBlank() {
            OAuthProperties properties = new OAuthProperties(
                    new OAuthProperties.Kakao(
                            "https://kapi.kakao.com/v2/user/me", "https://kapi.kakao.com/v1/user/unlink", null),
                    new OAuthProperties.Google(CERTS_URI, " "),
                    new OAuthProperties.Apple(
                            "https://appleid.test/keys",
                            List.of(),
                            "https://appleid.test/token",
                            "https://appleid.test/revoke",
                            null,
                            null,
                            null));
            MockEnvironment environment = new MockEnvironment();
            environment.setActiveProfiles("prod");

            assertThatThrownBy(() -> new GoogleTokenVerifier(properties, restClient, environment))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("구글 client-id 가 입력되지 않았습니다");
        }
    }

    @Nested
    @DisplayName("id token 을 공개키로 검증할 때")
    class Verify {

        @Test
        @DisplayName("서명과 aud·iss 가 유효하면 sub 와 email 을 반환한다")
        void returnsSubAndEmailWhenValid() {
            // given
            String idToken = idToken("https://accounts.google.com", CLIENT_ID);

            // when
            SocialIdentity social = verifier().verify(idToken);

            // then
            assertThat(social.providerUserId()).isEqualTo("google-sub-1");
            assertThat(social.email()).isEqualTo("user@gmail.com");
        }

        @Test
        @DisplayName("aud 가 클라이언트 ID 와 다르면 AUTH_TOKEN_INVALID 예외가 발생한다")
        void tokenInvalidWhenAudMismatch() {
            // given
            String idToken = idToken("https://accounts.google.com", "another-client");

            // when & then
            assertThatThrownBy(() -> verifier().verify(idToken))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.AUTH_TOKEN_INVALID);
        }

        @Test
        @DisplayName("만료된 토큰이면 만료 원인을 예외에 담는다")
        void wrapsExpirationCauseWhenExpired() {
            // given
            String idToken = idToken(
                    "https://accounts.google.com", CLIENT_ID, Instant.now().minusSeconds(300));

            // when & then
            assertThatThrownBy(() -> verifier().verify(idToken))
                    .isInstanceOf(FitsetClientErrorException.class)
                    .hasCauseInstanceOf(ExpiredJwtException.class);
        }
    }

    @Nested
    @DisplayName("구글 서버가 장애이면")
    class WhenGoogleUnavailable {

        @Test
        @DisplayName("공개키 조회가 5xx 면 AUTH_PROVIDER_UNAVAILABLE 예외가 발생한다")
        void providerUnavailableWhenCerts5xx() {
            // given
            server.reset();
            server.expect(requestTo(CERTS_URI)).andRespond(withServerError());
            String idToken = idToken("https://accounts.google.com", CLIENT_ID);

            // when & then
            assertThatThrownBy(() -> verifier().verify(idToken))
                    .isInstanceOf(FitsetServerErrorException.class)
                    .extracting("errorCode")
                    .isEqualTo(ServerErrorCode.AUTH_PROVIDER_UNAVAILABLE);
        }
    }

    private static String idToken(String issuer, String audience) {
        return idToken(issuer, audience, Instant.now().plusSeconds(300));
    }

    private static String idToken(String issuer, String audience, Instant expiration) {
        return Jwts.builder()
                .header()
                .keyId(KID)
                .and()
                .issuer(issuer)
                .audience()
                .add(audience)
                .and()
                .subject("google-sub-1")
                .claim("email", "user@gmail.com")
                .expiration(Date.from(expiration))
                .signWith((PrivateKey) KEY_PAIR.getPrivate(), Jwts.SIG.RS256)
                .compact();
    }

    private static String jwksJson() {
        RSAPublicKey publicKey = (RSAPublicKey) KEY_PAIR.getPublic();
        return """
                {"keys":[{"kty":"RSA","use":"sig","alg":"RS256","kid":"%s","n":"%s","e":"%s"}]}"""
                .formatted(KID, base64Url(publicKey.getModulus()), base64Url(publicKey.getPublicExponent()));
    }

    private static String base64Url(BigInteger value) {
        byte[] bytes = value.toByteArray();
        if (bytes.length > 1 && bytes[0] == 0) {
            bytes = Arrays.copyOfRange(bytes, 1, bytes.length);
        }
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static KeyPair generateKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
