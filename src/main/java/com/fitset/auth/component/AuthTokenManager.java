package com.fitset.auth.component;

import com.fitset.auth.domain.AuthToken;
import com.fitset.auth.domain.RefreshToken;
import com.fitset.auth.entity.RefreshTokenEntity;
import com.fitset.auth.jwt.JwtProvider;
import com.fitset.auth.repository.RefreshTokenRepository;
import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AuthTokenManager {

    private final JwtProvider jwtProvider;
    private final RefreshTokenGenerator refreshTokenGenerator;
    private final RefreshTokenRepository refreshTokenRepository;

    public AuthToken issue(UUID userId) {
        return new AuthToken(
                jwtProvider.createAccessToken(userId),
                issueRefreshToken(userId),
                jwtProvider.getAccessTokenTtlSeconds());
    }

    public AuthToken reissue(String refreshTokenValue) {
        RefreshTokenEntity entity = refreshTokenRepository.findByTokenValue(refreshTokenValue)
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_REFRESH_TOKEN_INVALID));
        toRefreshToken(entity).verifyNotExpired(Instant.now());

        String rotated = refreshTokenGenerator.generate();
        entity.apply(rotated, refreshTokenGenerator.expiresAt());

        return new AuthToken(
                jwtProvider.createAccessToken(entity.getUserId()),
                rotated,
                jwtProvider.getAccessTokenTtlSeconds());
    }

    public void revoke(UUID userId) {
        refreshTokenRepository.deleteByUserId(userId);
    }

    private String issueRefreshToken(UUID userId) {
        String tokenValue = refreshTokenGenerator.generate();
        Instant expiresAt = refreshTokenGenerator.expiresAt();

        refreshTokenRepository.findByUserId(userId).ifPresentOrElse(
                entity -> entity.apply(tokenValue, expiresAt),
                () -> refreshTokenRepository.save(new RefreshTokenEntity(userId, tokenValue, expiresAt)));

        return tokenValue;
    }

    private RefreshToken toRefreshToken(RefreshTokenEntity entity) {
        return new RefreshToken(
                entity.getId(), entity.getUserId(), entity.getTokenValue(), entity.getExpiresAt());
    }
}
