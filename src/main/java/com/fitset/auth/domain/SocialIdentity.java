package com.fitset.auth.domain;
public record SocialIdentity(
        String providerUserId,
        String email
) {
}
