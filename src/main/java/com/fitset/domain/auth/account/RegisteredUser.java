package com.fitset.domain.auth.account;


import java.util.UUID;

public record RegisteredUser(
        SocialUser user,
        boolean isNew
) {

    public UUID userId() {
        return user.getId();
    }
}
