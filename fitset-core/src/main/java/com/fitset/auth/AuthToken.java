package com.fitset.auth;

/**
 * 발급된 토큰 한 벌. 만료까지 함께 나르므로 비즈니스 계층이 토큰 기술을 알 필요가 없다.
 */
public record AuthToken(
        String accessToken,
        String refreshToken,
        long accessTokenExpiresIn
) {
}
