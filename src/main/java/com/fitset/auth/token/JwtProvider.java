package com.fitset.auth.token;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class JwtProvider {

    private final SigningKeyProvider keyProvider;
    private final Duration accessTokenTtl;
    private final Duration refreshTokenTtl;

    public JwtProvider(SigningKeyProvider keyProvider, JwtProperties properties) {
        this.keyProvider = keyProvider;
        this.accessTokenTtl = properties.accessTokenTtl();
        this.refreshTokenTtl = properties.refreshTokenTtl();
    }

    public String createAccessToken(UUID userId) {
        return createToken(userId, accessTokenTtl);
    }

    public String createRefreshToken(UUID userId) {
        return createToken(userId, refreshTokenTtl);
    }

    public UUID parseUserId(String token) {
        try {
            String subject = Jwts.parser().verifyWith(keyProvider.publicKey()).build()
                    .parseSignedClaims(token).getPayload().getSubject();
            return UUID.fromString(subject);
        } catch (JwtException | IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.AUTH_TOKEN_INVALID);
        }
    }

    public long getAccessTokenTtlSeconds() {
        return accessTokenTtl.toSeconds();
    }

    public Instant getRefreshTokenExpiresAt() {
        return Instant.now().plus(refreshTokenTtl);
    }

    private String createToken(UUID userId, Duration ttl) {
        Instant now = Instant.now();
        return Jwts.builder()
                .header().keyId(keyProvider.keyId()).and()
                .subject(userId.toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(ttl)))
                .signWith(keyProvider.privateKey(), Jwts.SIG.RS256)
                .compact();
    }
}
