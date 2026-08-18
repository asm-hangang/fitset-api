package com.fitset.auth.domain;
public record SocialUser(
        String providerUserId,
        String email
) {
}
