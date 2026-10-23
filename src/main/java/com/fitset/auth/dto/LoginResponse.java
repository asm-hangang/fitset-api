package com.fitset.auth.dto;

import com.fitset.auth.domain.LoginResult;
import com.fitset.auth.domain.SocialUser;
import java.util.UUID;

public record LoginResponse(
        String tokenType,
        String accessToken,
        String refreshToken,
        long accessTokenExpiresIn,
        boolean isNewUser,
        boolean hasProfile,
        boolean consentRequired,
        InnerUserResponse user
) {

    public static LoginResponse of(LoginResult loginResult) {
        return new LoginResponse(
                TokenResponse.TOKEN_TYPE,
                loginResult.token().accessToken(),
                loginResult.token().refreshToken(),
                loginResult.token().accessTokenExpiresIn(),
                loginResult.registeredUser().isNew(),
                loginResult.hasProfile(),
                loginResult.consentRequired(),
                InnerUserResponse.from(loginResult.registeredUser().user()));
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
