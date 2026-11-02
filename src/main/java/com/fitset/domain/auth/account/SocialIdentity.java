package com.fitset.domain.auth.account;


public record SocialIdentity(
        String providerUserId,
        String email
) {
}
