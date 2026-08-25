package com.fitset.auth.account;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;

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
