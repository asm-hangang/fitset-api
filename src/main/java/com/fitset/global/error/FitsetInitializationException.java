package com.fitset.global.error;


public class FitsetInitializationException extends RuntimeException {

    public FitsetInitializationException(InitializationErrorCode errorCode) {
        super(errorCode.getMessage());
    }

    public FitsetInitializationException(InitializationErrorCode errorCode, Throwable cause) {
        super(errorCode.getMessage(), cause);
    }
}
