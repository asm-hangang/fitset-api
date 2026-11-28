package com.fitset.domain.auth.account;

import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;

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
