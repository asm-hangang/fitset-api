package com.fitset.api.auth.login.dto;

import com.fitset.core.domain.auth.account.RegisteredUser;
import com.fitset.core.domain.auth.account.SocialUser;
import com.fitset.core.domain.auth.token.AuthToken;
import java.util.UUID;

public record LoginResponse(
        String tokenType,
        String accessToken,
        String refreshToken,
        long accessTokenExpiresIn,
        boolean isNewUser,
        boolean hasProfile,
        boolean consentRequired,
        UserResponse user
) {

    private static final String TOKEN_TYPE = "Bearer";

    public record UserResponse(
            UUID id,
            String provider,
            String email
    ) {

        public static UserResponse from(SocialUser user) {
            return new UserResponse(user.getId(), user.getProvider().name(), user.getEmail());
        }
    }

    public static LoginResponse of(
            AuthToken token,
            RegisteredUser registeredUser,
            boolean hasProfile,
            boolean consentRequired
    ) {
        return new LoginResponse(
                TOKEN_TYPE,
                token.accessToken(),
                token.refreshToken(),
                token.accessTokenExpiresIn(),
                registeredUser.isNew(),
                hasProfile,
                consentRequired,
                UserResponse.from(registeredUser.user()));
    }
}
