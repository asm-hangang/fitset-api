package com.fitset._common.exception;

public class ServerErrorException extends BusinessException {

    public ServerErrorException(ServerErrorCode errorCode) {
        super(errorCode);
    }
}
