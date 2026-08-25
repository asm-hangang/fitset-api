package com.fitset.auth.dto;

import com.fitset.auth.account.SocialUser;
import java.util.UUID;

public record LoginResponse(
        String tokenType,
        String accessToken,
        String refreshToken,
        long accessTokenExpiresIn,
        boolean isNewUser,
        boolean hasProfile,
        InnerUserResponse user
) {

    public static LoginResponse from(
            String tokenType,
            String accessToken,
            String refreshToken,
            long accessTokenExpiresIn,
            SocialUser user,
            boolean isNewUser,
            boolean hasProfile
    ) {
        return new LoginResponse(tokenType, accessToken, refreshToken, accessTokenExpiresIn,
                isNewUser, hasProfile, InnerUserResponse.from(user));
    }

    public record InnerUserResponse(
            UUID id,
            String provider,
            String email
    ) {

        public static InnerUserResponse from(SocialUser user) {
            return new InnerUserResponse(user.getId(), user.getProvider().name(), user.getEmail());
        }
    }
}
