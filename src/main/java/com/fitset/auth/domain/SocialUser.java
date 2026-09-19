package com.fitset.auth.domain;

import java.util.UUID;

public record SocialUser(
        UUID id,
        AuthProvider provider,
        String providerUserId,
        String email
) {
}
