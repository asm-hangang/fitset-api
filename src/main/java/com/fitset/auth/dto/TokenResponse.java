package com.fitset.auth.dto;
public record TokenResponse(
        String tokenType,
        String accessToken,
        String refreshToken,
        long accessTokenExpiresIn
) {

    public static TokenResponse from(
            String tokenType,
            String accessToken,
            String refreshToken,
            long accessTokenExpiresIn
    ) {
        return new TokenResponse(tokenType, accessToken, refreshToken, accessTokenExpiresIn);
    }
}
