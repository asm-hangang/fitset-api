package com.fitset.core.auth.domain;


import java.util.UUID;

public record RegisteredUser(
        SocialUser user,
        boolean isNew
) {

    public UUID userId() {
        return user.getId();
    }
}
