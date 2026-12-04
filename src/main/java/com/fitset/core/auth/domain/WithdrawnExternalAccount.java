package com.fitset.core.auth.domain;

import org.jspecify.annotations.Nullable;

public record WithdrawnExternalAccount(@Nullable String kakaoProviderUserId, @Nullable String appleRefreshToken) {

    public static WithdrawnExternalAccount of(@Nullable SocialUser user, @Nullable AppleToken appleToken) {
        String kakaoProviderUserId =
                user != null && user.getProvider() == AuthProvider.KAKAO ? user.getProviderUserId() : null;
        String appleRefreshToken = appleToken == null ? null : appleToken.getRefreshToken();

        return new WithdrawnExternalAccount(kakaoProviderUserId, appleRefreshToken);
    }
}
