package com.fitset.auth.domain;

/**
 * 지원하는 소셜 로그인 공급자. 요청의 문자열 provider는 {@link #from(String)}으로 변환하며,
 * 미지원 값은 예외로 거른다.
 */
public enum AuthProvider {

    KAKAO,
    GOOGLE;

    public static AuthProvider from(String value) {
        throw new UnsupportedOperationException("TODO(#20): 미구현 - provider 파싱/미지원 검증");
    }
}
