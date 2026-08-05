package com.fitset.auth.dto;

import com.fitset.user.dto.UserSummary;
import java.util.UUID;

public record LoginResponse(
        String tokenType,
        String accessToken,
        String refreshToken,
        long accessTokenExpiresIn,
        boolean isNewUser,
        boolean hasProfile,
        InnerUserResponse user) {

    public static LoginResponse from(
            String tokenType,
            String accessToken,
            String refreshToken,
            long accessTokenExpiresIn,
            UserSummary user,
            boolean hasProfile) {
        return new LoginResponse(tokenType, accessToken, refreshToken, accessTokenExpiresIn,
                user.isNewUser(), hasProfile, InnerUserResponse.from(user));
    }

    public record InnerUserResponse(UUID id, String provider, String email) {

        public static InnerUserResponse from(UserSummary user) {
            return new InnerUserResponse(user.id(), user.provider(), user.email());
        }
    }
}
