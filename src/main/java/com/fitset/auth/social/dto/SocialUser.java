package com.fitset.auth.social.dto;
public record SocialUser(
        String providerUserId,
        String email
) {
}
