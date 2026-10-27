package com.fitset.core.domain.common.exception.errorcode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ClientErrorCode implements ErrorCode {

    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "요청값이 올바르지 않습니다."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "인증에 실패했습니다."),
    AUTH_PROVIDER_UNSUPPORTED(HttpStatus.BAD_REQUEST, "지원하지 않는 소셜 로그인 공급자입니다."),
    AUTH_TOKEN_INVALID(HttpStatus.UNAUTHORIZED, "소셜 로그인 토큰이 유효하지 않습니다."),
    CONSENT_REQUIRED(HttpStatus.FORBIDDEN, "필수 항목 동의가 필요합니다."),
    CONSENT_VERSION_OUTDATED(HttpStatus.CONFLICT, "동의 화면 버전이 현재 버전과 다릅니다."),
    AUTH_REFRESH_TOKEN_INVALID(HttpStatus.UNAUTHORIZED, "리프레시 토큰이 유효하지 않습니다."),
    AUTH_REFRESH_TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED, "리프레시 토큰이 만료되었습니다. 다시 로그인해 주세요."),
    ADMIN_LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "아이디 또는 비밀번호가 올바르지 않습니다."),
    ADMIN_NOT_FOUND(HttpStatus.NOT_FOUND, "관리자를 찾을 수 없습니다."),
    PROFILE_NOT_FOUND(HttpStatus.NOT_FOUND, "프로필을 찾을 수 없습니다."),
    PROFILE_ALREADY_EXISTS(HttpStatus.CONFLICT, "이미 프로필이 존재합니다."),
    PROFILE_UNDER_AGE(HttpStatus.BAD_REQUEST, "만 14세 미만은 이용할 수 없습니다."),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "사용자를 찾을 수 없습니다."),
    FOLLOW_SELF_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "자기 자신은 팔로우할 수 없습니다."),
    BLOCK_SELF_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "자기 자신은 차단할 수 없습니다."),
    BODY_WEIGHT_LOG_NOT_FOUND(HttpStatus.NOT_FOUND, "체중 기록을 찾을 수 없습니다."),
    BODY_WEIGHT_LOG_FORBIDDEN(HttpStatus.FORBIDDEN, "해당 체중 기록에 접근할 수 없습니다."),
    EXERCISE_NOT_FOUND(HttpStatus.NOT_FOUND, "종목을 찾을 수 없습니다."),
    MUSCLE_NOT_FOUND(HttpStatus.NOT_FOUND, "근육을 찾을 수 없습니다."),
    EQUIPMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "장비를 찾을 수 없습니다."),
    ROUTINE_NOT_FOUND(HttpStatus.NOT_FOUND, "루틴을 찾을 수 없습니다."),
    ROUTINE_FORBIDDEN(HttpStatus.FORBIDDEN, "해당 루틴에 접근할 수 없습니다."),
    ROUTINE_DELETED(HttpStatus.CONFLICT, "삭제된 루틴입니다."),
    WORKOUT_NOT_FOUND(HttpStatus.NOT_FOUND, "운동 기록을 찾을 수 없습니다."),
    WORKOUT_FORBIDDEN(HttpStatus.FORBIDDEN, "해당 운동 기록에 접근할 수 없습니다."),
    WORKOUT_DELETED(HttpStatus.CONFLICT, "삭제된 운동 기록입니다."),
    FEED_NOT_FOUND(HttpStatus.NOT_FOUND, "피드를 찾을 수 없습니다."),
    FEED_FORBIDDEN(HttpStatus.FORBIDDEN, "해당 피드에 접근할 수 없습니다."),
    COMMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "댓글을 찾을 수 없습니다."),
    COMMENT_FORBIDDEN(HttpStatus.FORBIDDEN, "해당 댓글에 접근할 수 없습니다."),
    NOTIFICATION_NOT_FOUND(HttpStatus.NOT_FOUND, "알림을 찾을 수 없습니다."),
    NOTIFICATION_FORBIDDEN(HttpStatus.FORBIDDEN, "해당 알림에 접근할 수 없습니다."),
    REPORT_SELF_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "자신의 글·댓글이나 자기 자신은 신고할 수 없습니다."),
    REPORT_NOT_FOUND(HttpStatus.NOT_FOUND, "신고를 찾을 수 없습니다."),
    REPORT_ALREADY_HANDLED(HttpStatus.CONFLICT, "이미 처리된 신고입니다.");

    private final HttpStatus status;
    private final String message;
}
