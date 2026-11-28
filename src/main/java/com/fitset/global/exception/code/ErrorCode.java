package com.fitset.global.error;

public interface ErrorCode {

    String name();

    ErrorType getType();

    String getMessage();
}
