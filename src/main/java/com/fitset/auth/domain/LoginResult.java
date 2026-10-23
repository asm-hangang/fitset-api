package com.fitset.auth.domain;

public record LoginResult(
        RegisteredUser registeredUser,
        AuthToken token,
        boolean hasProfile,
        boolean consentRequired
) {
}
