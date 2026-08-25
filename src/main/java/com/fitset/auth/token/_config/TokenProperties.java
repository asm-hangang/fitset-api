package com.fitset.auth.token._config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

// prefix 는 배포 환경변수·SSM 파라미터와 얽혀 있어 그대로 둔다.
@ConfigurationProperties(prefix = "fitset.jwt")
public record TokenProperties(
        String privateKey,
        String keyId,
        Duration accessTokenTtl,
        Duration refreshTokenTtl
) {
}
