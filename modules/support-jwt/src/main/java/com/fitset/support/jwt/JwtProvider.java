package com.fitset.support.jwt;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

public class JwtProvider {

    private final RsaKeyProvider keyProvider;
    private final Duration accessTokenTtl;

    public JwtProvider(RsaKeyProvider keyProvider, Duration accessTokenTtl) {
        this.keyProvider = keyProvider;
        this.accessTokenTtl = accessTokenTtl;
    }

    public String createAccessToken(UUID userId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .header().keyId(keyProvider.keyId()).and()
                .subject(userId.toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessTokenTtl)))
                .signWith(keyProvider.privateKey(), Jwts.SIG.RS256)
                .compact();
    }

    public UUID parseUserId(String token) {
        try {
            String subject = Jwts.parser().verifyWith(keyProvider.publicKey()).build()
                    .parseSignedClaims(token).getPayload().getSubject();
            return UUID.fromString(subject);
        } catch (JwtException | IllegalArgumentException e) {
            throw new JwtDecodeException(e);
        }
    }

    public long getAccessTokenTtlSeconds() {
        return accessTokenTtl.toSeconds();
    }
}
