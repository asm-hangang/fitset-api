package com.fitset.auth.client;


import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.SocialIdentity;
import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.custom.FitsetErrorResponseException;
import com.fitset._common.exception.custom.FitsetInitializationException;
import com.fitset._common.exception.custom.FitsetServerErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset._common.exception.errorcode.InitializationErrorCode;
import com.fitset._common.exception.errorcode.ServerErrorCode;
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
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class GoogleTokenVerifier implements OAuthTokenVerifier {

    private static final Set<String> VALID_ISSUERS = Set.of("https://accounts.google.com", "accounts.google.com");

    private final String certsUri;
    private final String clientId;
    private final RestClient restClient;

    public GoogleTokenVerifier(
            OAuthProperties properties,
            @Qualifier("oauthRestClient") RestClient restClient,
            Environment environment
    ) {
        String clientId = properties.google().clientId();
        if (environment.matchesProfiles("dev | prod") && StringUtils.isBlank(clientId)) {
            throw new FitsetInitializationException(InitializationErrorCode.OAUTH_GOOGLE_CLIENT_ID_EMPTY);
        }
        this.certsUri = properties.google().certsUri();
        this.clientId = clientId;
        this.restClient = restClient;
    }

    @Override
    public boolean supports(AuthProvider provider) {
        return provider == AuthProvider.GOOGLE;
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
        if (!VALID_ISSUERS.contains(issuer)) {
            throw new FitsetClientErrorException(ClientErrorCode.AUTH_TOKEN_INVALID);
        }
    }

    private void validateAudience(Set<String> audience) {
        if (StringUtils.isNotBlank(clientId) && (audience == null || !audience.contains(clientId))) {
            throw new FitsetClientErrorException(ClientErrorCode.AUTH_TOKEN_INVALID);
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
