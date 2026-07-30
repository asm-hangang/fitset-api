package com.fitset.common.exception;

import lombok.Getter;

/**
 * 비즈니스 규칙 위반을 나타내는 단일 런타임 예외. 항상 {@link ErrorCode}를 들고 다닌다.
 * Service·Domain은 이 예외만 던지고, HTTP 변환은 전역 핸들러가 전담한다.
 */
@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }
}
