package com.fitset._common.exception.custom;

import com.fitset._common.exception.errorcode.ServerErrorCode;

public class FitsetServerErrorException extends FitsetErrorResponseException {

    public FitsetServerErrorException(ServerErrorCode errorCode) {
        super(errorCode);
    }

    public FitsetServerErrorException(ServerErrorCode errorCode, Throwable cause) {
        super(errorCode, cause);
    }
}
