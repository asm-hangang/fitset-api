package com.fitset.admin.dto;

public record AdminTokenResponse(
        String tokenType,
        String accessToken,
        long accessTokenExpiresIn
) {

    private static final String TOKEN_TYPE = "Bearer";

    public static AdminTokenResponse of(String accessToken, long accessTokenExpiresIn) {
        return new AdminTokenResponse(TOKEN_TYPE, accessToken, accessTokenExpiresIn);
    }
}
