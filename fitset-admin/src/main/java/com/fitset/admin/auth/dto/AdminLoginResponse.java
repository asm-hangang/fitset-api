package com.fitset.admin.auth.dto;

public record AdminLoginResponse(
        String tokenType,
        String accessToken,
        long accessTokenExpiresIn
) {

    private static final String TOKEN_TYPE = "Bearer";

    public AdminLoginResponse(String accessToken, long accessTokenExpiresIn) {
        this(TOKEN_TYPE, accessToken, accessTokenExpiresIn);
    }
}
