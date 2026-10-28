package com.fitset.core.infra.oauth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fitset.core.domain.auth.account.SocialIdentity;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.custom.FitsetInitializationException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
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
        server.expect(requestTo(CERTS_URI))
                .andRespond(withSuccess(jwksJson(), MediaType.APPLICATION_JSON));
        restClient = builder.build();
    }

    private AppleTokenVerifier verifier() {
        return new AppleTokenVerifier(properties(List.of(IOS_BUNDLE_ID, ANDROID_SERVICE_ID)), restClient, new MockEnvironment());
    }

    private static OAuthProperties properties(List<String> clientIds) {
        return new OAuthProperties(
                new OAuthProperties.Kakao("https://kapi.kakao.com/v2/user/me", "https://kapi.kakao.com/v1/user/unlink", null),
                new OAuthProperties.Google("https://oauth2.test/certs", null),
                new OAuthProperties.Apple(CERTS_URI, clientIds, "https://appleid.test/token", "https://appleid.test/revoke", null, null, null));
    }

    @Nested
    class dev_prod_에서는_clientIds_없이_기동할_수_없다 {

        @Test
        void clientIds_가_비면_예외() {
            MockEnvironment environment = new MockEnvironment();
            environment.setActiveProfiles("prod");

            assertThatThrownBy(() -> new AppleTokenVerifier(properties(List.of()), restClient, environment))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("애플 client-ids 가 입력되지 않았습니다");
        }
    }

    @Nested
    class 애플_identity_token을_공개키로_검증한다 {

        @Test
        void 서명과_aud_iss가_유효하면_sub와_email을_반환한다() {
            // given
            String identityToken = identityToken(APPLE_ISSUER, IOS_BUNDLE_ID);

            // when
            SocialIdentity social = verifier().verify(identityToken);

            // then
            assertThat(social.providerUserId()).isEqualTo("001234.abcdef.5678");
            assertThat(social.email()).isEqualTo("relay@privaterelay.appleid.com");
        }

        @Test
        void 허용한_clientIds_중_어느_것이_aud여도_통과한다() {
            // given
            String identityToken = identityToken(APPLE_ISSUER, ANDROID_SERVICE_ID);

            // when
            SocialIdentity social = verifier().verify(identityToken);

            // then
            assertThat(social.providerUserId()).isEqualTo("001234.abcdef.5678");
        }

        @Test
        void aud가_허용한_clientIds_에_없으면_AUTH_TOKEN_INVALID_예외() {
            // given
            String identityToken = identityToken(APPLE_ISSUER, "com.other.app");

            // when & then
            assertThatThrownBy(() -> verifier().verify(identityToken))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.AUTH_TOKEN_INVALID);
        }

        @Test
        void iss가_애플이_아니면_AUTH_TOKEN_INVALID_예외() {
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
                .header().keyId(KID).and()
                .issuer(issuer)
                .audience().add(audience).and()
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
