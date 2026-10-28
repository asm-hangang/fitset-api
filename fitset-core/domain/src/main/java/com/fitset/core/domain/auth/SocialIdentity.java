package com.fitset.core.domain.auth;

public record SocialIdentity(
        String providerUserId,
        String email
) {
}
