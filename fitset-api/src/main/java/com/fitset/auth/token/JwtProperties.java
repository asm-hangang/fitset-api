package com.fitset.auth.token;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fitset.jwt")
public record JwtProperties(
        String privateKey,
        String keyId,
        Duration accessTokenTtl,
        Duration refreshTokenTtl) {
}
