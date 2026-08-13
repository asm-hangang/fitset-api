package com.fitset.auth;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RefreshTokenManager {

    private final RefreshTokenRepository refreshTokenRepository;
    private final RefreshTokenGenerator refreshTokenGenerator;

    /**
     * 사용자당 refresh 토큰은 하나만 유지한다. 이미 있으면 회전시키고 없으면 발급한다.
     */
    public String issue(UUID userId) {
        String tokenValue = refreshTokenGenerator.generate();
        Instant expiresAt = refreshTokenGenerator.expiresAt();

        refreshTokenRepository.findByUserId(userId).ifPresentOrElse(
                token -> token.rotate(tokenValue, expiresAt),
                () -> refreshTokenRepository.save(RefreshToken.issue(userId, tokenValue, expiresAt)));

        return tokenValue;
    }

    /**
     * 저장된 토큰을 확인하고 새 값으로 회전시킨다. 쓴 토큰은 즉시 무효가 된다.
     */
    public RotatedToken rotate(String tokenValue) {
        RefreshToken storedToken = refreshTokenRepository.findByTokenValue(tokenValue)
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_REFRESH_TOKEN_INVALID));
        storedToken.validateNotExpired(Instant.now());

        String rotated = refreshTokenGenerator.generate();
        storedToken.rotate(rotated, refreshTokenGenerator.expiresAt());

        return new RotatedToken(storedToken.getUserId(), rotated);
    }

    public void revoke(UUID userId) {
        refreshTokenRepository.deleteByUserId(userId);
    }

    public record RotatedToken(UUID userId, String tokenValue) {
    }
}
