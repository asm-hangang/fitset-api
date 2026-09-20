package com.fitset._common.exception;

public interface ErrorCode {

    String name();

    int getStatus();

    String getMessage();
}
