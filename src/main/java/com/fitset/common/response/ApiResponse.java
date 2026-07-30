package com.fitset.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fitset.common.web.TraceIdHolder;
import java.util.List;

/**
 * 모든 응답의 최상위 래퍼. 성공은 {@code data}, 실패는 {@code error}를 담고,
 * 공통으로 {@code traceId}를 포함한다. traceId는 필터가 채운 값을 주입한다.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(String traceId, T data, ApiError error) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(TraceIdHolder.get(), data, null);
    }

    public static ApiResponse<Void> error(String code, String message) {
        return error(code, message, List.of());
    }

    public static ApiResponse<Void> error(String code, String message, List<FieldErrorDetail> details) {
        return new ApiResponse<>(TraceIdHolder.get(), null, new ApiError(code, message, details));
    }
}
