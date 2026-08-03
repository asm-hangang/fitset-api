package com.fitset.auth.token;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 자체 JWT 발급·검증. access/refresh 토큰을 발급하고, 토큰에서 사용자 식별자를 복원한다.
 * 검증 실패(위조·만료)는 {@code BusinessException}으로 던진다.
 */
@Component
@RequiredArgsConstructor
public class JwtProvider {

    private final JwtProperties jwtProperties;

    public String createAccessToken(UUID userId) {
        throw new UnsupportedOperationException("TODO(#20): 미구현 - access 토큰 발급");
    }

    public String createRefreshToken(UUID userId) {
        throw new UnsupportedOperationException("TODO(#20): 미구현 - refresh 토큰 발급");
    }

    public UUID parseUserId(String token) {
        throw new UnsupportedOperationException("TODO(#20): 미구현 - 토큰 검증 및 사용자 식별자 복원");
    }

    public long getAccessTokenTtlSeconds() {
        throw new UnsupportedOperationException("TODO(#20): 미구현 - access 만료(초) 반환");
    }
}
