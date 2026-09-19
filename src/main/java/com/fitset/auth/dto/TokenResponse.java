package com.fitset.auth.dto;

import com.fitset.auth.domain.AuthToken;

public record TokenResponse(
        String tokenType,
        String accessToken,
        String refreshToken,
        long accessTokenExpiresIn
) {

    // 스킴 이름은 와이어 포맷의 일부다. 토큰을 만드는 쪽이 아니라 응답이 안다.
    static final String TOKEN_TYPE = "Bearer";

    public static TokenResponse from(AuthToken token) {
        return new TokenResponse(
                TOKEN_TYPE, token.accessToken(), token.refreshToken(), token.accessTokenExpiresIn());
    }
}
