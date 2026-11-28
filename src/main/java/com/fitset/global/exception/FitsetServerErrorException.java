package com.fitset.global.exception;

import com.fitset.global.exception.code.ServerErrorCode;

public class FitsetServerErrorException extends FitsetErrorResponseException {

    public FitsetServerErrorException(ServerErrorCode errorCode) {
        super(errorCode);
    }

    public FitsetServerErrorException(ServerErrorCode errorCode, Throwable cause) {
        super(errorCode, cause);
    }
}
