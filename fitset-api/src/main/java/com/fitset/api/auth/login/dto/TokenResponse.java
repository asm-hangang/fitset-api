package com.fitset.api.auth.login.dto;

import com.fitset.core.domain.auth.token.AuthToken;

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
