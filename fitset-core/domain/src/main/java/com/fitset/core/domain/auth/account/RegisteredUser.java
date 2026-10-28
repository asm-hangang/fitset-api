package com.fitset.core.domain.auth.account;


public record RegisteredUser(
        SocialUser user,
        boolean isNew
) {
}
