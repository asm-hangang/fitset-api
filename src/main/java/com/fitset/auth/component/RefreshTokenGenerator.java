package com.fitset.auth.component;

import com.fitset.auth.jwt.TokenProperties;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import org.springframework.stereotype.Component;

@Component
public class RefreshTokenGenerator {

    private static final int TOKEN_BYTES = 32;

    private final SecureRandom secureRandom = new SecureRandom();
    private final Duration ttl;

    public RefreshTokenGenerator(TokenProperties properties) {
        this.ttl = properties.refreshTokenTtl();
    }

    public String generate() {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public Instant expiresAt() {
        return Instant.now().plus(ttl);
    }
}
