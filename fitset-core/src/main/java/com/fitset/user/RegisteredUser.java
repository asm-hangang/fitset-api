package com.fitset.user;

public record RegisteredUser(
        User user,
        boolean isNew
) {
}
