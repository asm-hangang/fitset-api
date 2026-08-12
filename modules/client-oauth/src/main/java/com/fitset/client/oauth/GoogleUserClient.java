package com.fitset.client.oauth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Header;
import io.jsonwebtoken.Jwts;
import java.math.BigInteger;
import java.security.Key;
import java.security.KeyFactory;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.web.client.RestClient;

public class GoogleUserClient {

    private static final Set<String> VALID_ISSUERS = Set.of("https://accounts.google.com", "accounts.google.com");

    private final String certsUri;
    private final String clientId;
    private final RestClient restClient;

    public GoogleUserClient(String certsUri, String clientId) {
        this(certsUri, clientId, OAuthRestClients.createDefault());
    }

    // 테스트에서 클라이언트를 갈아끼우기 위한 생성자. 이 모듈 밖에서는 쓰지 않는다.
    GoogleUserClient(String certsUri, String clientId, RestClient restClient) {
        this.certsUri = certsUri;
        this.clientId = clientId;
        this.restClient = restClient;
    }

    public OAuthUser verify(String idToken) {
        try {
            Claims claims = Jwts.parser()
                    .keyLocator(this::locatePublicKey)
                    .build()
                    .parseSignedClaims(idToken)
                    .getPayload();
            validateIssuer(claims.getIssuer());
            validateAudience(claims.getAudience());
            return new OAuthUser(claims.getSubject(), claims.get("email", String.class));
        } catch (OAuthClientException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new OAuthClientException("구글 id_token 검증에 실패했습니다.", e);
        }
    }

    private void validateIssuer(String issuer) {
        if (!VALID_ISSUERS.contains(issuer)) {
            throw new OAuthClientException("구글 id_token 의 iss 가 유효하지 않습니다.");
        }
    }

    private void validateAudience(Set<String> audience) {
        if (clientId != null && !clientId.isBlank() && (audience == null || !audience.contains(clientId))) {
            throw new OAuthClientException("구글 id_token 의 aud 가 유효하지 않습니다.");
        }
    }

    private Key locatePublicKey(Header header) {
        String kid = (String) header.get("kid");
        Object keys = fetchJwks().get("keys");
        if (!(keys instanceof List<?> keyList)) {
            return null;
        }
        return keyList.stream()
                .filter(Map.class::isInstance)
                .map(Map.class::cast)
                .filter(jwk -> kid != null && kid.equals(jwk.get("kid")))
                .findFirst()
                .map(this::toRsaPublicKey)
                .orElse(null);
    }

    private Map<?, ?> fetchJwks() {
        Map<?, ?> jwks = restClient.get().uri(certsUri).retrieve().body(Map.class);
        if (jwks == null) {
            throw new OAuthClientException("구글 JWKS 응답이 비어 있습니다.");
        }
        return jwks;
    }

    private Key toRsaPublicKey(Map<?, ?> jwk) {
        try {
            BigInteger modulus = new BigInteger(1, Base64.getUrlDecoder().decode((String) jwk.get("n")));
            BigInteger exponent = new BigInteger(1, Base64.getUrlDecoder().decode((String) jwk.get("e")));
            return KeyFactory.getInstance("RSA").generatePublic(new RSAPublicKeySpec(modulus, exponent));
        } catch (Exception e) {
            throw new OAuthClientException("구글 JWKS 의 공개키를 해석하지 못했습니다.", e);
        }
    }
}
