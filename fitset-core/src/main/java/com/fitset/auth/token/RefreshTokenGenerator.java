package com.fitset.auth.token;

import java.time.Instant;

/**
 * refresh 토큰 발급의 명세. 구현은 기술 모듈이 갖는다.
 * core 는 토큰을 무엇으로 어떻게 만드는지 알지 않는다.
 */
public interface RefreshTokenGenerator {

    String generate();

    Instant expiresAt();
}
