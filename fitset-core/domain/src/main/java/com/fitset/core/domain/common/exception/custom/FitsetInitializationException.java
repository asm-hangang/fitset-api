package com.fitset.core.domain.common.exception.custom;

import com.fitset.core.domain.common.exception.errorcode.InitializationErrorCode;

public class FitsetInitializationException extends RuntimeException {

    public FitsetInitializationException(InitializationErrorCode errorCode) {
        super(errorCode.getMessage());
    }
}
