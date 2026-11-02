package com.fitset.global.error;


public class FitsetServerErrorException extends FitsetErrorResponseException {

    public FitsetServerErrorException(ServerErrorCode errorCode) {
        super(errorCode);
    }

    public FitsetServerErrorException(ServerErrorCode errorCode, Throwable cause) {
        super(errorCode, cause);
    }
}
