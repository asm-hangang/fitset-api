package com.fitset.global.error;


public class FitsetInitializationException extends RuntimeException {

    public FitsetInitializationException(InitializationErrorCode errorCode) {
        super(errorCode.getMessage());
    }
}
