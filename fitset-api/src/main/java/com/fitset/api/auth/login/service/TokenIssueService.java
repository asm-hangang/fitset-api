package com.fitset.api.auth.login.service;

import com.fitset.core.domain.auth.token.AuthToken;
import com.fitset.core.domain.auth.token.RefreshToken;
import com.fitset.core.domain.auth.token.RefreshTokenRepository;
import com.fitset.core.infra.jwt.JwtProvider;
import com.fitset.core.infra.jwt.RefreshTokenGenerator;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TokenIssueService {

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

        refreshTokenRepository.findByUserId(userId).ifPresentOrElse(
                entity -> entity.apply(tokenValue, expiresAt),
                () -> refreshTokenRepository.save(new RefreshToken(userId, tokenValue, expiresAt)));

        return tokenValue;
    }
}
