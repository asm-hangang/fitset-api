package com.fitset._common.exception.custom;

import com.fitset._common.exception.errorcode.InitializationErrorCode;

public class FitsetInitializationException extends RuntimeException {

    public FitsetInitializationException(InitializationErrorCode errorCode) {
        super(errorCode.getMessage());
    }
}
