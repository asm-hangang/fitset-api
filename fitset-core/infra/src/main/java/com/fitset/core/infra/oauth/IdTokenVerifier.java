package com.fitset.core.infra.oauth;

import com.fitset.core.domain.auth.account.SocialIdentity;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.custom.FitsetServerErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.common.exception.errorcode.ServerErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Header;
import io.jsonwebtoken.Jwts;
import java.math.BigInteger;
import java.security.Key;
import java.security.KeyFactory;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

abstract class IdTokenVerifier implements OAuthTokenVerifier {

    private final String certsUri;
    private final Set<String> validIssuers;
    private final Set<String> audiences;
    private final RestClient restClient;

    protected IdTokenVerifier(String certsUri, Set<String> validIssuers, Set<String> audiences, RestClient restClient) {
        this.certsUri = certsUri;
        this.validIssuers = validIssuers;
        this.audiences = audiences;
        this.restClient = restClient;
    }

    @Override
    public SocialIdentity verify(String idToken) {
        try {
            Claims claims = Jwts.parser()
                    .keyLocator(this::locatePublicKey)
                    .build()
                    .parseSignedClaims(idToken)
                    .getPayload();
            validateIssuer(claims.getIssuer());
            validateAudience(claims.getAudience());
            return new SocialIdentity(claims.getSubject(), claims.get("email", String.class));
        } catch (FitsetErrorResponseException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new FitsetClientErrorException(ClientErrorCode.AUTH_TOKEN_INVALID, e);
        }
    }

    private void validateIssuer(String issuer) {
        if (!validIssuers.contains(issuer)) {
            throw new FitsetClientErrorException(ClientErrorCode.AUTH_TOKEN_INVALID);
        }
    }

    private void validateAudience(Set<String> audience) {
        if (!audiences.isEmpty() && (audience == null || Collections.disjoint(audiences, audience))) {
            throw new FitsetClientErrorException(ClientErrorCode.AUTH_TOKEN_INVALID);
        }
    }

    private @Nullable Key locatePublicKey(Header header) {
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
        try {
            Map<?, ?> jwks = restClient.get().uri(certsUri).retrieve().body(Map.class);
            if (jwks == null) {
                throw new FitsetClientErrorException(ClientErrorCode.AUTH_TOKEN_INVALID);
            }
            return jwks;
        } catch (RestClientException e) {
            throw new FitsetServerErrorException(ServerErrorCode.AUTH_PROVIDER_UNAVAILABLE, e);
        }
    }

    private Key toRsaPublicKey(Map<?, ?> jwk) {
        try {
            BigInteger modulus = new BigInteger(1, Base64.getUrlDecoder().decode((String) jwk.get("n")));
            BigInteger exponent = new BigInteger(1, Base64.getUrlDecoder().decode((String) jwk.get("e")));
            return KeyFactory.getInstance("RSA").generatePublic(new RSAPublicKeySpec(modulus, exponent));
        } catch (Exception e) {
            throw new FitsetClientErrorException(ClientErrorCode.AUTH_TOKEN_INVALID, e);
        }
    }
}
