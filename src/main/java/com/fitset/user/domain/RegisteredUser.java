package com.fitset.user.domain;
public record RegisteredUser(
        User user,
        boolean isNew
) {
}
