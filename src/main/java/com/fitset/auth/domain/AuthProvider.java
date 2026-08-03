package com.fitset.auth.domain;

public enum AuthProvider {

    KAKAO,
    GOOGLE;

    public static AuthProvider from(String value) {
        throw new UnsupportedOperationException("TODO(#20): 미구현 - provider 파싱/미지원 검증");
    }
}
