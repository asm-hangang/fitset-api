package com.fitset.support.token;

import com.fitset.auth.token.AccessTokenProvider;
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
public class JwtProvider implements AccessTokenProvider {

    private final RsaKeyProvider keyProvider;
    private final Duration accessTokenTtl;

    public JwtProvider(RsaKeyProvider keyProvider, TokenProperties properties) {
        this.keyProvider = keyProvider;
        this.accessTokenTtl = properties.accessTokenTtl();
    }

    @Override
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

    @Override
    public UUID parseUserId(String token) {
        try {
            String subject = Jwts.parser().verifyWith(keyProvider.publicKey()).build()
                    .parseSignedClaims(token).getPayload().getSubject();
            return UUID.fromString(subject);
        } catch (JwtException | IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.AUTH_TOKEN_INVALID);
        }
    }

    @Override
    public long getAccessTokenTtlSeconds() {
        return accessTokenTtl.toSeconds();
    }
}
