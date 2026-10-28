package com.fitset.core.infra.oauth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fitset.core.domain.auth.account.SocialIdentity;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.custom.FitsetInitializationException;
import com.fitset.core.domain.common.exception.custom.FitsetServerErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.common.exception.errorcode.ServerErrorCode;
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
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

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
        server.expect(requestTo(CERTS_URI))
                .andRespond(withSuccess(jwksJson(), MediaType.APPLICATION_JSON));
        restClient = builder.build();
    }

    private GoogleTokenVerifier verifier() {
        OAuthProperties properties = new OAuthProperties(
                new OAuthProperties.Kakao("https://kapi.kakao.com/v2/user/me", "https://kapi.kakao.com/v1/user/unlink", null),
                new OAuthProperties.Google(CERTS_URI, CLIENT_ID),
                new OAuthProperties.Apple("https://appleid.test/keys", List.of(), "https://appleid.test/token", "https://appleid.test/revoke", null, null, null));
        return new GoogleTokenVerifier(properties, restClient, new MockEnvironment());
    }

    @Nested
    class dev_prod_에서는_clientId_없이_기동할_수_없다 {

        @Test
        void clientId_가_비면_예외() {
            OAuthProperties properties = new OAuthProperties(
                    new OAuthProperties.Kakao("https://kapi.kakao.com/v2/user/me", "https://kapi.kakao.com/v1/user/unlink", null),
                    new OAuthProperties.Google(CERTS_URI, " "),
                    new OAuthProperties.Apple("https://appleid.test/keys", List.of(), "https://appleid.test/token", "https://appleid.test/revoke", null, null, null));
            MockEnvironment environment = new MockEnvironment();
            environment.setActiveProfiles("prod");

            assertThatThrownBy(() -> new GoogleTokenVerifier(properties, restClient, environment))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("구글 client-id 가 입력되지 않았습니다");
        }
    }

    @Nested
    class 구글_id_token을_공개키로_검증한다 {

        @Test
        void 서명과_aud_iss가_유효하면_sub와_email을_반환한다() {
            // given
            String idToken = idToken("https://accounts.google.com", CLIENT_ID);

            // when
            SocialIdentity social = verifier().verify(idToken);

            // then
            assertThat(social.providerUserId()).isEqualTo("google-sub-1");
            assertThat(social.email()).isEqualTo("user@gmail.com");
        }

        @Test
        void aud가_클라이언트ID와_다르면_AUTH_TOKEN_INVALID_예외() {
            // given
            String idToken = idToken("https://accounts.google.com", "another-client");

            // when & then
            assertThatThrownBy(() -> verifier().verify(idToken))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.AUTH_TOKEN_INVALID);
        }

        @Test
        void 만료된_토큰이면_만료_원인을_예외에_담는다() {
            // given
            String idToken = idToken("https://accounts.google.com", CLIENT_ID, Instant.now().minusSeconds(300));

            // when & then
            assertThatThrownBy(() -> verifier().verify(idToken))
                    .isInstanceOf(FitsetClientErrorException.class)
                    .hasCauseInstanceOf(ExpiredJwtException.class);
        }
    }

    @Nested
    class 구글_서버_장애는_서버_오류로_알린다 {

        @Test
        void 공개키_조회가_5xx면_AUTH_PROVIDER_UNAVAILABLE_예외() {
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
                .header().keyId(KID).and()
                .issuer(issuer)
                .audience().add(audience).and()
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
