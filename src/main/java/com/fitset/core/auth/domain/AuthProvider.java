package com.fitset.core.auth.domain;

import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;

public enum AuthProvider {
    KAKAO,
    GOOGLE,
    APPLE;

    public static AuthProvider from(String value) {
        if (value == null) {
            throw new FitsetClientErrorException(ClientErrorCode.AUTH_PROVIDER_UNSUPPORTED);
        }
        try {
            return AuthProvider.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new FitsetClientErrorException(ClientErrorCode.AUTH_PROVIDER_UNSUPPORTED);
        }
    }
}
