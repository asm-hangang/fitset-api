package com.fitset.core.auth.infra;

import com.fitset.core.auth.domain.AuthProvider;
import com.fitset.global.exception.FitsetInitializationException;
import com.fitset.global.exception.code.InitializationErrorCode;
import io.jsonwebtoken.Jwts;
import java.security.KeyFactory;
import java.security.interfaces.ECPrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.Map;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Slf4j
public class AppleTokenClient {

    private static final String AUDIENCE = "https://appleid.apple.com";
    private static final Duration CLIENT_SECRET_TTL = Duration.ofMinutes(5);

    private final String tokenUri;
    private final String revokeUri;
    private final @Nullable String clientId;
    private final String teamId;
    private final String keyId;
    private final @Nullable ECPrivateKey privateKey;
    private final RestClient restClient;

    public AppleTokenClient(
            OAuthProperties properties, @Qualifier("oauthRestClient") RestClient restClient, Environment environment) {
        OAuthProperties.Apple apple = properties.apple();
        boolean configured = StringUtils.isNoneBlank(apple.teamId(), apple.keyId(), apple.privateKey());
        if (environment.matchesProfiles("dev | prod") && !configured) {
            throw new FitsetInitializationException(InitializationErrorCode.OAUTH_APPLE_KEY_EMPTY);
        }
        this.tokenUri = apple.tokenUri();
        this.revokeUri = apple.revokeUri();
        this.clientId = apple.clientIds().isEmpty() ? null : apple.clientIds().getFirst();
        this.teamId = apple.teamId();
        this.keyId = apple.keyId();
        this.privateKey = configured ? loadPrivateKey(apple.privateKey()) : null;
        this.restClient = restClient;
    }

    public Optional<String> exchange(AuthProvider provider, @Nullable String authorizationCode) {
        if (provider != AuthProvider.APPLE || StringUtils.isBlank(authorizationCode) || privateKey == null) {
            return Optional.empty();
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret());
        form.add("code", authorizationCode);
        form.add("grant_type", "authorization_code");
        try {
            Map<?, ?> body = restClient
                    .post()
                    .uri(tokenUri)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(Map.class);
            return Optional.ofNullable(body).map(response -> (String) response.get("refresh_token"));
        } catch (RestClientException e) {
            log.error("애플 authorization code 교환 실패: {}", e.getMessage());
            return Optional.empty();
        }
    }

    public void revoke(String refreshToken) {
        if (privateKey == null) {
            return;
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret());
        form.add("token", refreshToken);
        form.add("token_type_hint", "refresh_token");
        try {
            restClient
                    .post()
                    .uri(revokeUri)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            log.error("애플 토큰 revoke 실패: {}", e.getMessage());
        }
    }

    private String clientSecret() {
        Instant now = Instant.now();
        return Jwts.builder()
                .header()
                .keyId(keyId)
                .and()
                .issuer(teamId)
                .subject(clientId)
                .audience()
                .add(AUDIENCE)
                .and()
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(CLIENT_SECRET_TTL)))
                .signWith(privateKey, Jwts.SIG.ES256)
                .compact();
    }

    private static ECPrivateKey loadPrivateKey(String pem) {
        String base64 = pem.replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");
        try {
            byte[] der = Base64.getDecoder().decode(base64);
            return (ECPrivateKey) KeyFactory.getInstance("EC").generatePrivate(new PKCS8EncodedKeySpec(der));
        } catch (Exception e) {
            throw new FitsetInitializationException(InitializationErrorCode.OAUTH_APPLE_PRIVATE_KEY_INVALID, e);
        }
    }
}
