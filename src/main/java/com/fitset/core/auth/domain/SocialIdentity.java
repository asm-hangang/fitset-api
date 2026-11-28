package com.fitset.core.auth.domain;


public record SocialIdentity(
        String providerUserId,
        String email
) {
}
