package com.fitset.core.domain.auth.account;


public record SocialIdentity(
        String providerUserId,
        String email
) {
}
