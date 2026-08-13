package com.fitset.auth;

import com.fitset.common.BusinessException;
import com.fitset.common.DataAccess;
import java.util.UUID;

/**
 * 액세스 토큰 발급·해석의 명세. 구현은 기술 모듈이 갖는다.
 * core 는 어떤 토큰 기술을 쓰는지 알지 않는다.
 */
@DataAccess
public interface AccessTokenProvider {

    String createAccessToken(UUID userId);

    /**
     * @throws com.fitset.common.exception.BusinessException 토큰을 해석할 수 없으면
     *         {@code AUTH_TOKEN_INVALID}
     */
    UUID parseUserId(String token);

    long getAccessTokenTtlSeconds();
}
