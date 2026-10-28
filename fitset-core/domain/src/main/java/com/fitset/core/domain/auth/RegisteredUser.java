package com.fitset.core.domain.auth;

public record RegisteredUser(
        SocialUser user,
        boolean isNew
) {
}
