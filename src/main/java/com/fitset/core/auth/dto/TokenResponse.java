package com.fitset.core.auth.dto;

import com.fitset.core.auth.domain.AuthToken;

public record TokenResponse(
        String tokenType,
        String accessToken,
        String refreshToken,
        long accessTokenExpiresIn
) {

    private static final String TOKEN_TYPE = "Bearer";

    public TokenResponse(String accessToken, String refreshToken, long accessTokenExpiresIn) {
        this(TOKEN_TYPE, accessToken, refreshToken, accessTokenExpiresIn);
    }

    public static TokenResponse from(AuthToken token) {
        return new TokenResponse(token.accessToken(), token.refreshToken(), token.accessTokenExpiresIn());
    }
}
