package com.fitset._common.exception;

public class ClientErrorException extends BusinessException {

    public ClientErrorException(ClientErrorCode errorCode) {
        super(errorCode);
    }
}
