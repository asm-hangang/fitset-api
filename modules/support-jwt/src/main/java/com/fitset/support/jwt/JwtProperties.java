package com.fitset.support.jwt;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * refresh 토큰 만료는 이 모듈의 관심사가 아니라 바인딩하지 않는다.
 * 같은 prefix 를 실행 모듈의 RefreshTokenProperties 가 나눠 쓴다.
 */
@ConfigurationProperties(prefix = "fitset.jwt")
public record JwtProperties(
        String privateKey,
        String keyId,
        Duration accessTokenTtl) {
}
