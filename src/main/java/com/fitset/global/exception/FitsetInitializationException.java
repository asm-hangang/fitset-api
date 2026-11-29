package com.fitset.global.exception;

import com.fitset.global.exception.code.InitializationErrorCode;

public class FitsetInitializationException extends RuntimeException {

    public FitsetInitializationException(InitializationErrorCode errorCode) {
        super(errorCode.getMessage());
    }

    public FitsetInitializationException(InitializationErrorCode errorCode, Throwable cause) {
        super(errorCode.getMessage(), cause);
    }
}
