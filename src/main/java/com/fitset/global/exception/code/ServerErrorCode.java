package com.fitset.global.exception.code;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ServerErrorCode implements ErrorCode {
    INTERNAL_ERROR(ErrorType.INTERNAL, "서버 내부 오류가 발생했습니다."),
    AUTH_PROVIDER_UNAVAILABLE(ErrorType.INTERNAL, "소셜 로그인 서버와 통신하지 못했습니다. 잠시 후 다시 시도해 주세요."),
    ANALYTICS_UNAVAILABLE(ErrorType.INTERNAL, "앱 이용 지표(BigQuery)를 읽지 못했습니다. 잠시 후 다시 시도해 주세요.");

    private final ErrorType type;
    private final String message;
}
