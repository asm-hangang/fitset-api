package com.fitset.auth.token;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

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
