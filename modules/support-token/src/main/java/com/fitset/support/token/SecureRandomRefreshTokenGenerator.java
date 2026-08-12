package com.fitset.support.token;

import com.fitset.auth.token.RefreshTokenGenerator;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import org.springframework.stereotype.Component;

/**
 * refresh 토큰은 JWT 가 아니라 의미 없는 난수 문자열이다. 서버가 저장해 두고 대조하므로
 * 토큰 자체가 정보를 담을 이유가 없고, 담지 않는 편이 유출 시 피해가 작다.
 */
@Component
public class SecureRandomRefreshTokenGenerator implements RefreshTokenGenerator {

    private static final int TOKEN_BYTES = 32;

    private final SecureRandom secureRandom = new SecureRandom();
    private final Duration ttl;

    public SecureRandomRefreshTokenGenerator(TokenProperties properties) {
        this.ttl = properties.refreshTokenTtl();
    }

    @Override
    public String generate() {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    @Override
    public Instant expiresAt() {
        return Instant.now().plus(ttl);
    }
}
