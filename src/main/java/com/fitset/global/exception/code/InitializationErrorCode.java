package com.fitset.global.exception.code;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum InitializationErrorCode {
    MEDIA_PROPERTIES_EMPTY("미디어 base-url·bucket 이 입력되지 않았습니다"),
    TEST_LOGIN_PROVIDER_USER_ID_EMPTY("테스트 로그인 provider-user-id 가 입력되지 않았습니다"),
    TEST_LOGIN_KEY_EMPTY("테스트 로그인 key 가 입력되지 않았습니다"),

    JWT_ACCESS_TOKEN_TTL_EMPTY("액세스 토큰 만료 기간이 입력되지 않았습니다"),
    JWT_ACCESS_TOKEN_TTL_INVALID("액세스 토큰 만료 기간은 양수여야 합니다"),
    JWT_REFRESH_TOKEN_TTL_EMPTY("리프레시 토큰 만료 기간이 입력되지 않았습니다"),
    JWT_REFRESH_TOKEN_TTL_INVALID("리프레시 토큰 만료 기간은 양수여야 합니다"),
    JWT_PRIVATE_KEY_EMPTY("JWT 개인키가 입력되지 않았습니다"),
    JWT_KEY_ID_EMPTY("JWT keyId 가 입력되지 않았습니다"),
    JWT_PRIVATE_KEY_INVALID("JWT 개인키(PKCS#8 PEM) 로딩에 실패했습니다"),
    JWT_PUBLIC_KEY_DERIVATION_FAILED("JWT 공개키 파생에 실패했습니다"),
    JWT_KEY_PAIR_GENERATION_FAILED("JWT 키페어 생성에 실패했습니다"),

    OAUTH_KAKAO_PROPERTIES_EMPTY("카카오 OAuth 구성 요소들이 입력되지 않았습니다"),
    OAUTH_KAKAO_ADMIN_KEY_EMPTY("카카오 admin-key 가 입력되지 않았습니다"),
    OAUTH_GOOGLE_PROPERTIES_EMPTY("구글 OAuth 구성 요소들이 입력되지 않았습니다"),
    OAUTH_GOOGLE_CLIENT_ID_EMPTY("구글 client-id 가 입력되지 않았습니다"),
    OAUTH_APPLE_PROPERTIES_EMPTY("애플 OAuth 구성 요소들이 입력되지 않았습니다"),
    OAUTH_APPLE_CLIENT_IDS_EMPTY("애플 client-ids 가 입력되지 않았습니다"),
    OAUTH_APPLE_KEY_EMPTY("애플 Sign in with Apple 키(team-id·key-id·private-key)가 입력되지 않았습니다"),
    OAUTH_APPLE_PRIVATE_KEY_INVALID("애플 Sign in with Apple 개인키(PKCS#8 PEM) 로딩에 실패했습니다"),

    ML_MODEL_PROPERTIES_EMPTY("운동 인식 모델 구성 요소들이 입력되지 않았습니다");

    private final String message;
}
