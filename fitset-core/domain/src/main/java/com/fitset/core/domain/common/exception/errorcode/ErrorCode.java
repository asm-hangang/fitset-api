package com.fitset.core.domain.common.exception.errorcode;

public interface ErrorCode {

    String name();

    ErrorType getType();

    String getMessage();
}
