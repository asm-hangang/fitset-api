package com.fitset.auth.domain;
public record RegisteredUser(
        SocialUser user,
        boolean isNew
) {
}
