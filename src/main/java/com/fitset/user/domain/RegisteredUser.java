package com.fitset.user.domain;
public record RegisteredUser(
        SocialUser user,
        boolean isNew
) {
}
