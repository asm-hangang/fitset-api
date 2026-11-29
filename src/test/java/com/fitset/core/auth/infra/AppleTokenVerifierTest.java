package com.fitset.core.auth.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fitset.core.auth.domain.SocialIdentity;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.FitsetInitializationException;
import com.fitset.global.exception.code.ClientErrorCode;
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

@DisplayName("Apple 토큰 검증기")
class AppleTokenVerifierTest {

    private static final String CERTS_URI = "https://appleid.test/auth/keys";
    private static final String APPLE_ISSUER = "https://appleid.apple.com";
    private static final String IOS_BUNDLE_ID = "com.fitset.ios";
    private static final String ANDROID_SERVICE_ID = "com.fitset.android.signin";
    private static final String KID = "apple-kid";

    private static final KeyPair KEY_PAIR = generateKeyPair();

    private RestClient restClient;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(CERTS_URI)).andRespond(withSuccess(jwksJson(), MediaType.APPLICATION_JSON));
        restClient = builder.build();
    }

    private AppleTokenVerifier verifier() {
        return new AppleTokenVerifier(
                properties(List.of(IOS_BUNDLE_ID, ANDROID_SERVICE_ID)), restClient, new MockEnvironment());
    }

    private static OAuthProperties properties(List<String> clientIds) {
        return new OAuthProperties(
                new OAuthProperties.Kakao(
                        "https://kapi.kakao.com/v2/user/me", "https://kapi.kakao.com/v1/user/unlink", null),
                new OAuthProperties.Google("https://oauth2.test/certs", null),
                new OAuthProperties.Apple(
                        CERTS_URI,
                        clientIds,
                        "https://appleid.test/token",
                        "https://appleid.test/revoke",
                        null,
                        null,
                        null));
    }

    @Nested
    @DisplayName("dev·prod 에서 기동할 때")
    class Startup {

        @Test
        @DisplayName("clientIds 가 비면 예외가 발생한다")
        void throwsWhenClientIdsBlank() {
            MockEnvironment environment = new MockEnvironment();
            environment.setActiveProfiles("prod");

            assertThatThrownBy(() -> new AppleTokenVerifier(properties(List.of()), restClient, environment))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("애플 client-ids 가 입력되지 않았습니다");
        }
    }

    @Nested
    @DisplayName("identity token 을 공개키로 검증할 때")
    class Verify {

        @Test
        @DisplayName("서명과 aud·iss 가 유효하면 sub 와 email 을 반환한다")
        void returnsSubAndEmailWhenValid() {
            // given
            String identityToken = identityToken(APPLE_ISSUER, IOS_BUNDLE_ID);

            // when
            SocialIdentity social = verifier().verify(identityToken);

            // then
            assertThat(social.providerUserId()).isEqualTo("001234.abcdef.5678");
            assertThat(social.email()).isEqualTo("relay@privaterelay.appleid.com");
        }

        @Test
        @DisplayName("허용한 clientIds 중 어느 것이 aud 여도 통과한다")
        void passesWithAnyAllowedClientId() {
            // given
            String identityToken = identityToken(APPLE_ISSUER, ANDROID_SERVICE_ID);

            // when
            SocialIdentity social = verifier().verify(identityToken);

            // then
            assertThat(social.providerUserId()).isEqualTo("001234.abcdef.5678");
        }

        @Test
        @DisplayName("aud 가 허용한 clientIds 에 없으면 AUTH_TOKEN_INVALID 예외가 발생한다")
        void tokenInvalidWhenAudNotAllowed() {
            // given
            String identityToken = identityToken(APPLE_ISSUER, "com.other.app");

            // when & then
            assertThatThrownBy(() -> verifier().verify(identityToken))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.AUTH_TOKEN_INVALID);
        }

        @Test
        @DisplayName("iss 가 애플이 아니면 AUTH_TOKEN_INVALID 예외가 발생한다")
        void tokenInvalidWhenIssNotApple() {
            // given
            String identityToken = identityToken("https://accounts.google.com", IOS_BUNDLE_ID);

            // when & then
            assertThatThrownBy(() -> verifier().verify(identityToken))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.AUTH_TOKEN_INVALID);
        }
    }

    private static String identityToken(String issuer, String audience) {
        return Jwts.builder()
                .header()
                .keyId(KID)
                .and()
                .issuer(issuer)
                .audience()
                .add(audience)
                .and()
                .subject("001234.abcdef.5678")
                .claim("email", "relay@privaterelay.appleid.com")
                .expiration(Date.from(Instant.now().plusSeconds(300)))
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
