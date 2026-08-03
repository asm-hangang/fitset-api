package com.fitset.auth.dto;

public record LoginResponse(
        String tokenType,
        String accessToken,
        String refreshToken,
        long accessTokenExpiresIn,
        boolean isNewUser,
        UserSummaryResponse user) {
}
