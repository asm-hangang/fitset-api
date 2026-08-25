package com.fitset.auth.social;
public record SocialUser(
        String providerUserId,
        String email
) {
}
