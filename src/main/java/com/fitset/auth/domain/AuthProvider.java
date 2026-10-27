package com.fitset.auth.domain;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;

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
