package com.fitset.core.auth.service;

import com.fitset.core.auth.domain.AuthToken;
import com.fitset.core.auth.domain.RefreshToken;
import com.fitset.core.auth.repository.RefreshTokenRepository;
import com.fitset.global.security.token.JwtProvider;
import com.fitset.global.security.token.RefreshTokenGenerator;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TokenIssuer {

    private final JwtProvider jwtProvider;
    private final RefreshTokenGenerator refreshTokenGenerator;
    private final RefreshTokenRepository refreshTokenRepository;

    public AuthToken issue(UUID userId) {
        String accessToken = jwtProvider.createAccessToken(userId);
        String refreshToken = issueRefreshToken(userId);

        return new AuthToken(accessToken, refreshToken, jwtProvider.getAccessTokenTtlSeconds());
    }

    private String issueRefreshToken(UUID userId) {
        String tokenValue = refreshTokenGenerator.generate();
        Instant expiresAt = refreshTokenGenerator.expiresAt();

        refreshTokenRepository
                .findByUserId(userId)
                .ifPresentOrElse(
                        entity -> entity.apply(tokenValue, expiresAt),
                        () -> refreshTokenRepository.save(new RefreshToken(userId, tokenValue, expiresAt)));

        return tokenValue;
    }
}
