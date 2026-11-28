package com.fitset.global.exception.code;

public interface ErrorCode {

    String name();

    ErrorType getType();

    String getMessage();
}
