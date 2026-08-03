package com.fitset.auth.token;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT 서명·만료 설정. {@code fitset.jwt.*} 로 주입한다.
 */
@ConfigurationProperties(prefix = "fitset.jwt")
public record JwtProperties(String secret, Duration accessTokenTtl, Duration refreshTokenTtl) {
}
