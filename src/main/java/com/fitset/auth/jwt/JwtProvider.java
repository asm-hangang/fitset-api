package com.fitset.auth.jwt;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class JwtProvider {

    private final RsaKeyProvider keyProvider;
    private final Duration accessTokenTtl;

    public JwtProvider(RsaKeyProvider keyProvider, TokenProperties properties) {
        this.keyProvider = keyProvider;
        this.accessTokenTtl = properties.accessTokenTtl();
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
            throw new FitsetClientErrorException(ClientErrorCode.AUTH_TOKEN_INVALID);
        }
    }

    public long getAccessTokenTtlSeconds() {
        return accessTokenTtl.toSeconds();
    }
}
