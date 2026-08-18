package com.fitset.auth.infra;

import com.fitset.common.DataAccess;
import java.util.UUID;

@DataAccess
public interface AccessTokenProvider {

    String createAccessToken(UUID userId);

    UUID parseUserId(String token);

    long getAccessTokenTtlSeconds();
}
