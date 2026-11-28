package com.fitset.global.exception;

import com.fitset.global.exception.code.ErrorCode;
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
