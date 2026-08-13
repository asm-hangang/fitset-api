package com.fitset.auth;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.common.Implement;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@Implement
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

    /**
     * 저장된 refresh 토큰을 확인해 새 값으로 회전시키고 access 토큰을 다시 발급한다.
     * 쓴 refresh 토큰은 즉시 무효가 된다.
     */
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

    /** 사용자당 refresh 토큰은 하나만 유지한다. 이미 있으면 회전시키고 없으면 발급한다. */
    private String issueRefreshToken(UUID userId) {
        String tokenValue = refreshTokenGenerator.generate();
        Instant expiresAt = refreshTokenGenerator.expiresAt();

        refreshTokenRepository.findByUserId(userId).ifPresentOrElse(
                token -> token.rotate(tokenValue, expiresAt),
                () -> refreshTokenRepository.save(RefreshToken.issue(userId, tokenValue, expiresAt)));

        return tokenValue;
    }
}
