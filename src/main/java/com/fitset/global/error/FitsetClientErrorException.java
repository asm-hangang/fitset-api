package com.fitset.global.error;


public class FitsetClientErrorException extends FitsetErrorResponseException {

    public FitsetClientErrorException(ClientErrorCode errorCode) {
        super(errorCode);
    }

    public FitsetClientErrorException(ClientErrorCode errorCode, Throwable cause) {
        super(errorCode, cause);
    }
}
