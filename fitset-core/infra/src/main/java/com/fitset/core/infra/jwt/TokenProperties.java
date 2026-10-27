package com.fitset.core.infra.jwt;

import com.fitset.core.domain.common.exception.custom.FitsetInitializationException;
import com.fitset.core.domain.common.exception.errorcode.InitializationErrorCode;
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

    public TokenProperties {
        if (accessTokenTtl == null) {
            throw new FitsetInitializationException(InitializationErrorCode.JWT_ACCESS_TOKEN_TTL_EMPTY);
        }
        if (!accessTokenTtl.isPositive()) {
            throw new FitsetInitializationException(InitializationErrorCode.JWT_ACCESS_TOKEN_TTL_INVALID);
        }
        if (refreshTokenTtl == null) {
            throw new FitsetInitializationException(InitializationErrorCode.JWT_REFRESH_TOKEN_TTL_EMPTY);
        }
        if (!refreshTokenTtl.isPositive()) {
            throw new FitsetInitializationException(InitializationErrorCode.JWT_REFRESH_TOKEN_TTL_INVALID);
        }
    }
}
