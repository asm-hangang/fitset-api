package com.fitset.common;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    INVALID_REQUEST(400, "요청값이 올바르지 않습니다."),
    INVALID_API_VERSION(400, "API 버전이 올바르지 않습니다."),
    UNAUTHORIZED(401, "인증에 실패했습니다."),
    AUTH_PROVIDER_UNSUPPORTED(400, "지원하지 않는 소셜 로그인 공급자입니다."),
    AUTH_TOKEN_INVALID(401, "소셜 로그인 토큰이 유효하지 않습니다."),
    PRIVACY_CONSENT_REQUIRED(403, "개인정보 처리방침 동의가 필요합니다."),
    AUTH_REFRESH_TOKEN_INVALID(401, "리프레시 토큰이 유효하지 않습니다."),
    AUTH_REFRESH_TOKEN_EXPIRED(401, "리프레시 토큰이 만료되었습니다. 다시 로그인해 주세요."),
    PROFILE_NOT_FOUND(404, "프로필을 찾을 수 없습니다."),
    PROFILE_ALREADY_EXISTS(409, "이미 프로필이 존재합니다."),
    BODY_WEIGHT_LOG_NOT_FOUND(404, "체중 기록을 찾을 수 없습니다."),
    BODY_WEIGHT_LOG_FORBIDDEN(403, "해당 체중 기록에 접근할 수 없습니다."),
    EXERCISE_NOT_FOUND(404, "종목을 찾을 수 없습니다."),
    MUSCLE_NOT_FOUND(404, "근육을 찾을 수 없습니다."),
    EQUIPMENT_NOT_FOUND(404, "장비를 찾을 수 없습니다."),
    ROUTINE_NOT_FOUND(404, "루틴을 찾을 수 없습니다."),
    ROUTINE_FORBIDDEN(403, "해당 루틴에 접근할 수 없습니다."),
    WORKOUT_NOT_FOUND(404, "운동 기록을 찾을 수 없습니다."),
    WORKOUT_FORBIDDEN(403, "해당 운동 기록에 접근할 수 없습니다."),
    INTERNAL_ERROR(500, "서버 내부 오류가 발생했습니다.");

    // 웹 기술을 모르기 위해 HttpStatus 대신 상태 코드 값만 갖는다. 변환은 GlobalExceptionHandler 가 한다.
    private final int status;
    private final String message;
}
