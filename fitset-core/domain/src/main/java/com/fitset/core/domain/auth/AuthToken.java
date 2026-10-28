package com.fitset.core.domain.auth;

public record AuthToken(
        String accessToken,
        String refreshToken,
        long accessTokenExpiresIn
) {
}
