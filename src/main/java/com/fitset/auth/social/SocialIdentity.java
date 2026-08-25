package com.fitset.auth.social;
public record SocialIdentity(
        String providerUserId,
        String email
) {
}
