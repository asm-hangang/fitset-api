package com.fitset.auth.domain;

import com.fitset._common.exception.ClientErrorCode;
import com.fitset._common.exception.ClientErrorException;

public enum AuthProvider {

    KAKAO,
    GOOGLE;

    public static AuthProvider from(String value) {
        if (value == null) {
            throw new ClientErrorException(ClientErrorCode.AUTH_PROVIDER_UNSUPPORTED);
        }
        try {
            return AuthProvider.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ClientErrorException(ClientErrorCode.AUTH_PROVIDER_UNSUPPORTED);
        }
    }
}
