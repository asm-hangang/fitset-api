package com.fitset.core.domain.auth.account;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;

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
