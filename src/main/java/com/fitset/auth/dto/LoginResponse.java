package com.fitset.auth.dto;

import com.fitset.user.dto.UserSummary;
import java.util.UUID;

public record LoginResponse(
        String tokenType,
        String accessToken,
        String refreshToken,
        long accessTokenExpiresIn,
        boolean isNewUser,
        InnerUserResponse user) {

    private static final String TOKEN_TYPE = "Bearer";

    public static LoginResponse from(
            String accessToken, String refreshToken, long accessTokenExpiresIn, UserSummary user) {
        return new LoginResponse(TOKEN_TYPE, accessToken, refreshToken, accessTokenExpiresIn,
                user.isNewUser(), InnerUserResponse.from(user));
    }

    public record InnerUserResponse(UUID id, String provider, String email) {

        public static InnerUserResponse from(UserSummary user) {
            return new InnerUserResponse(user.id(), user.provider(), user.email());
        }
    }
}
