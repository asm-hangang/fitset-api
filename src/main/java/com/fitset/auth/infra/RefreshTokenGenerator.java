package com.fitset.auth.infra;

import java.time.Instant;

public interface RefreshTokenGenerator {

    String generate();

    Instant expiresAt();
}
