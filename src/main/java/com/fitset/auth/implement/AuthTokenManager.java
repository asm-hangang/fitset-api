package com.fitset.auth.implement;

import com.fitset.auth.domain.AuthToken;
import com.fitset.auth.domain.RefreshToken;
import com.fitset.auth.infra.AccessTokenProvider;
import com.fitset.auth.infra.RefreshTokenGenerator;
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

    private final AccessTokenProvider accessTokenProvider;
    private final RefreshTokenGenerator refreshTokenGenerator;
    private final RefreshTokenRepository refreshTokenRepository;

    public AuthToken issue(UUID userId) {
        return new AuthToken(
                accessTokenProvider.createAccessToken(userId),
                issueRefreshToken(userId),
                accessTokenProvider.getAccessTokenTtlSeconds());
    }

    public AuthToken reissue(String refreshTokenValue) {
        RefreshToken storedToken = refreshTokenRepository.findByTokenValue(refreshTokenValue)
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_REFRESH_TOKEN_INVALID));
        storedToken.validateNotExpired(Instant.now());

        String rotated = refreshTokenGenerator.generate();
        storedToken.rotate(rotated, refreshTokenGenerator.expiresAt());

        return new AuthToken(
                accessTokenProvider.createAccessToken(storedToken.getUserId()),
                rotated,
                accessTokenProvider.getAccessTokenTtlSeconds());
    }

    public void revoke(UUID userId) {
        refreshTokenRepository.deleteByUserId(userId);
    }

    private String issueRefreshToken(UUID userId) {
        String tokenValue = refreshTokenGenerator.generate();
        Instant expiresAt = refreshTokenGenerator.expiresAt();

        refreshTokenRepository.findByUserId(userId).ifPresentOrElse(
                token -> token.rotate(tokenValue, expiresAt),
                () -> refreshTokenRepository.save(RefreshToken.issue(userId, tokenValue, expiresAt)));

        return tokenValue;
    }
}
