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

    public record InnerUserResponse(UUID id, String provider, String email) {

        public static InnerUserResponse from(UserSummary user) {
            return new InnerUserResponse(user.id(), user.provider(), user.email());
        }
    }
}
