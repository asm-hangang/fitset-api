package com.fitset.global.exception.code;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ClientErrorCode implements ErrorCode {
    INVALID_REQUEST(ErrorType.INVALID_INPUT, "요청값이 올바르지 않습니다."),
    UNAUTHORIZED(ErrorType.UNAUTHENTICATED, "인증에 실패했습니다."),
    AUTH_PROVIDER_UNSUPPORTED(ErrorType.INVALID_INPUT, "지원하지 않는 소셜 로그인 공급자입니다."),
    AUTH_TOKEN_INVALID(ErrorType.UNAUTHENTICATED, "소셜 로그인 토큰이 유효하지 않습니다."),
    CONSENT_REQUIRED(ErrorType.FORBIDDEN, "필수 항목 동의가 필요합니다."),
    CONSENT_VERSION_OUTDATED(ErrorType.CONFLICT, "동의 화면 버전이 현재 버전과 다릅니다."),
    AUTH_REFRESH_TOKEN_INVALID(ErrorType.UNAUTHENTICATED, "리프레시 토큰이 유효하지 않습니다."),
    AUTH_REFRESH_TOKEN_EXPIRED(ErrorType.UNAUTHENTICATED, "리프레시 토큰이 만료되었습니다. 다시 로그인해 주세요."),
    ADMIN_LOGIN_FAILED(ErrorType.UNAUTHENTICATED, "아이디 또는 비밀번호가 올바르지 않습니다."),
    ADMIN_LOGIN_LOCKED(ErrorType.UNAUTHENTICATED, "로그인에 5번 실패해 30분 동안 잠겼습니다. 잠시 후 다시 시도해 주세요."),
    ADMIN_NOT_FOUND(ErrorType.NOT_FOUND, "관리자를 찾을 수 없습니다."),
    PROFILE_NOT_FOUND(ErrorType.NOT_FOUND, "프로필을 찾을 수 없습니다."),
    PROFILE_ALREADY_EXISTS(ErrorType.CONFLICT, "이미 프로필이 존재합니다."),
    NICKNAME_DUPLICATED(ErrorType.CONFLICT, "이미 사용 중인 닉네임입니다."),
    PROFILE_UNDER_AGE(ErrorType.INVALID_INPUT, "만 14세 미만은 이용할 수 없습니다."),
    NICKNAME_NOT_ALLOWED(ErrorType.INVALID_INPUT, "사용할 수 없는 단어가 들어간 닉네임입니다."),
    USER_NOT_FOUND(ErrorType.NOT_FOUND, "사용자를 찾을 수 없습니다."),
    FOLLOW_SELF_NOT_ALLOWED(ErrorType.INVALID_INPUT, "자기 자신은 팔로우할 수 없습니다."),
    BLOCK_SELF_NOT_ALLOWED(ErrorType.INVALID_INPUT, "자기 자신은 차단할 수 없습니다."),
    BODY_WEIGHT_LOG_NOT_FOUND(ErrorType.NOT_FOUND, "체중 기록을 찾을 수 없습니다."),
    BODY_WEIGHT_LOG_FORBIDDEN(ErrorType.FORBIDDEN, "해당 체중 기록에 접근할 수 없습니다."),
    EXERCISE_NOT_FOUND(ErrorType.NOT_FOUND, "종목을 찾을 수 없습니다."),
    MUSCLE_NOT_FOUND(ErrorType.NOT_FOUND, "근육을 찾을 수 없습니다."),
    EQUIPMENT_NOT_FOUND(ErrorType.NOT_FOUND, "장비를 찾을 수 없습니다."),
    ROUTINE_NOT_FOUND(ErrorType.NOT_FOUND, "루틴을 찾을 수 없습니다."),
    ROUTINE_FORBIDDEN(ErrorType.FORBIDDEN, "해당 루틴에 접근할 수 없습니다."),
    ROUTINE_DELETED(ErrorType.CONFLICT, "삭제된 루틴입니다."),
    WORKOUT_NOT_FOUND(ErrorType.NOT_FOUND, "운동 기록을 찾을 수 없습니다."),
    WORKOUT_FORBIDDEN(ErrorType.FORBIDDEN, "해당 운동 기록에 접근할 수 없습니다."),
    WORKOUT_DELETED(ErrorType.CONFLICT, "삭제된 운동 기록입니다."),
    FEED_NOT_FOUND(ErrorType.NOT_FOUND, "피드를 찾을 수 없습니다."),
    FEED_FORBIDDEN(ErrorType.FORBIDDEN, "해당 피드에 접근할 수 없습니다."),
    COMMENT_NOT_FOUND(ErrorType.NOT_FOUND, "댓글을 찾을 수 없습니다."),
    COMMENT_FORBIDDEN(ErrorType.FORBIDDEN, "해당 댓글에 접근할 수 없습니다."),
    NOTIFICATION_NOT_FOUND(ErrorType.NOT_FOUND, "알림을 찾을 수 없습니다."),
    NOTIFICATION_FORBIDDEN(ErrorType.FORBIDDEN, "해당 알림에 접근할 수 없습니다."),
    REPORT_SELF_NOT_ALLOWED(ErrorType.INVALID_INPUT, "자신의 글·댓글이나 자기 자신은 신고할 수 없습니다."),
    REPORT_NOT_FOUND(ErrorType.NOT_FOUND, "신고를 찾을 수 없습니다."),
    REPORT_ALREADY_HANDLED(ErrorType.CONFLICT, "이미 처리된 신고입니다.");

    private final ErrorType type;
    private final String message;
}
