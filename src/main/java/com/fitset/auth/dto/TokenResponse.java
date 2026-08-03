package com.fitset.auth.dto;

/**
 * 토큰 재발급 응답. refresh 회전 시 새 refresh 토큰도 함께 반환한다.
 */
public record TokenResponse(
        String tokenType,
        String accessToken,
        String refreshToken,
        long accessTokenExpiresIn) {
}
