package com.fitset.auth;

public record SocialUser(
        String providerUserId,
        String email
) {
}
