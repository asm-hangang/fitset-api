package com.fitset.core.domain.common.exception.errorcode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ServerErrorCode implements ErrorCode {

    INTERNAL_ERROR("INTERNAL_SERVER_ERROR", "서버 내부 오류가 발생했습니다."),
    AUTH_PROVIDER_UNAVAILABLE("INTERNAL_SERVER_ERROR", "소셜 로그인 서버와 통신하지 못했습니다. 잠시 후 다시 시도해 주세요.");

    private final String status;
    private final String message;
}
