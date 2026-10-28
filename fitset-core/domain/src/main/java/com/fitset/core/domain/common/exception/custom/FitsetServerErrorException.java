package com.fitset.core.domain.common.exception.custom;

import com.fitset.core.domain.common.exception.errorcode.ServerErrorCode;

public class FitsetServerErrorException extends FitsetErrorResponseException {

    public FitsetServerErrorException(ServerErrorCode errorCode) {
        super(errorCode);
    }

    public FitsetServerErrorException(ServerErrorCode errorCode, Throwable cause) {
        super(errorCode, cause);
    }
}
