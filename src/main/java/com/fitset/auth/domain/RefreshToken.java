package com.fitset.auth.domain;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import java.time.Instant;
import java.util.UUID;

public record RefreshToken(
        UUID id,
        UUID userId,
        String tokenValue,
        Instant expiresAt
) {

    public void verifyNotExpired(Instant now) {
        if (expiresAt.isBefore(now)) {
            throw new BusinessException(ErrorCode.AUTH_REFRESH_TOKEN_EXPIRED);
        }
    }
}
