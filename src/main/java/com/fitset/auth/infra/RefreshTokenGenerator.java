package com.fitset.auth.infra;

import com.fitset.common.DataAccess;
import java.time.Instant;

@DataAccess
public interface RefreshTokenGenerator {

    String generate();

    Instant expiresAt();
}
