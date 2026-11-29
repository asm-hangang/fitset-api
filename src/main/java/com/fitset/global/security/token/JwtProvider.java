package com.fitset.global.security.token;

import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

public class JwtProvider {

    private static final String SCOPE_CLAIM = "scope";
    private static final String ADMIN_SCOPE = "admin";
    private static final Duration ADMIN_ACCESS_TOKEN_TTL = Duration.ofHours(8);

    private final RsaKeyProvider keyProvider;
    private final Duration accessTokenTtl;

    public JwtProvider(RsaKeyProvider keyProvider, TokenProperties properties) {
        this.keyProvider = keyProvider;
        this.accessTokenTtl = properties.accessTokenTtl();
    }

    public String createAccessToken(UUID userId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .header()
                .keyId(keyProvider.keyId())
                .and()
                .subject(userId.toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessTokenTtl)))
                .signWith(keyProvider.privateKey(), Jwts.SIG.RS256)
                .compact();
    }

    public String createAdminAccessToken(UUID adminId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .header()
                .keyId(keyProvider.keyId())
                .and()
                .subject(adminId.toString())
                .claim(SCOPE_CLAIM, ADMIN_SCOPE)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(ADMIN_ACCESS_TOKEN_TTL)))
                .signWith(keyProvider.privateKey(), Jwts.SIG.RS256)
                .compact();
    }

    public UUID parseUserId(String token) {
        Claims claims = parseClaims(token);
        if (claims.get(SCOPE_CLAIM) != null) {
            throw new FitsetClientErrorException(ClientErrorCode.AUTH_TOKEN_INVALID);
        }
        return UUID.fromString(claims.getSubject());
    }

    public UUID parseAdminId(String token) {
        Claims claims = parseClaims(token);
        if (!ADMIN_SCOPE.equals(claims.get(SCOPE_CLAIM))) {
            throw new FitsetClientErrorException(ClientErrorCode.AUTH_TOKEN_INVALID);
        }
        return UUID.fromString(claims.getSubject());
    }

    private Claims parseClaims(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(keyProvider.publicKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (JwtException | IllegalArgumentException e) {
            throw new FitsetClientErrorException(ClientErrorCode.AUTH_TOKEN_INVALID, e);
        }
    }

    public long getAccessTokenTtlSeconds() {
        return accessTokenTtl.toSeconds();
    }

    public long getAdminAccessTokenTtlSeconds() {
        return ADMIN_ACCESS_TOKEN_TTL.toSeconds();
    }
}
