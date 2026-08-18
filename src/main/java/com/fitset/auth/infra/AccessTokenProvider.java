package com.fitset.auth.infra;

import java.util.UUID;

public interface AccessTokenProvider {

    String createAccessToken(UUID userId);

    UUID parseUserId(String token);

    long getAccessTokenTtlSeconds();
}
