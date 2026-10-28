package com.fitset.core.domain.common.exception.custom;

import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;

public class FitsetClientErrorException extends FitsetErrorResponseException {

    public FitsetClientErrorException(ClientErrorCode errorCode) {
        super(errorCode);
    }

    public FitsetClientErrorException(ClientErrorCode errorCode, Throwable cause) {
        super(errorCode, cause);
    }
}
