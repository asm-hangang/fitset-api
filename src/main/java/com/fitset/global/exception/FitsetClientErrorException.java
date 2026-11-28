package com.fitset.global.exception;

import com.fitset.global.exception.code.ClientErrorCode;

public class FitsetClientErrorException extends FitsetErrorResponseException {

    public FitsetClientErrorException(ClientErrorCode errorCode) {
        super(errorCode);
    }

    public FitsetClientErrorException(ClientErrorCode errorCode, Throwable cause) {
        super(errorCode, cause);
    }
}
