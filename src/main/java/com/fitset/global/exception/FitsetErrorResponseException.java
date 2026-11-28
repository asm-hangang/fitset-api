package com.fitset.global.error;

import lombok.Getter;

@Getter
public abstract class FitsetErrorResponseException extends RuntimeException {

    private final ErrorCode errorCode;

    protected FitsetErrorResponseException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    protected FitsetErrorResponseException(ErrorCode errorCode, Throwable cause) {
        super(errorCode.getMessage(), cause);
        this.errorCode = errorCode;
    }
}
