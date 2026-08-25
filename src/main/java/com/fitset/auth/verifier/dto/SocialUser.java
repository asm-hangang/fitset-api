package com.fitset.auth.verifier.dto;
public record SocialUser(
        String providerUserId,
        String email
) {
}
