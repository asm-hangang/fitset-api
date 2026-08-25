package com.fitset.auth.token;

import java.time.Instant;

public interface RefreshTokenGenerator {

    String generate();

    Instant expiresAt();
}
