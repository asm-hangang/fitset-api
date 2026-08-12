package com.fitset.auth.token;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 같은 prefix 의 나머지 값(개인키·keyId·access 만료)은 support-jwt 모듈이 바인딩한다.
 */
@ConfigurationProperties(prefix = "fitset.jwt")
public record RefreshTokenProperties(Duration refreshTokenTtl) {
}
