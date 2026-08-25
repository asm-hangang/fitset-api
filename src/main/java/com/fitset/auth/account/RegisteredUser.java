package com.fitset.auth.account;
public record RegisteredUser(
        SocialUser user,
        boolean isNew
) {
}
