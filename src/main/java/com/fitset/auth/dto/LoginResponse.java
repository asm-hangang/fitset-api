package com.fitset.auth.dto;

/**
 * 소셜 로그인 성공 응답. 앱 자체 JWT(access·refresh)와 사용자 요약을 담는다.
 */
public record LoginResponse(
        String tokenType,
        String accessToken,
        String refreshToken,
        long accessTokenExpiresIn,
        boolean isNewUser,
        UserSummaryResponse user) {
}
