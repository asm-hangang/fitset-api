package com.fitset.auth.domain;

import com.fitset._common.exception.BusinessException;
import com.fitset._common.exception.ErrorCode;

public enum AuthProvider {

    KAKAO,
    GOOGLE;

    public static AuthProvider from(String value) {
        if (value == null) {
            throw new BusinessException(ErrorCode.AUTH_PROVIDER_UNSUPPORTED);
        }
        try {
            return AuthProvider.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.AUTH_PROVIDER_UNSUPPORTED);
        }
    }
}
