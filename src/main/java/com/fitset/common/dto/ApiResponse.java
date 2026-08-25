package com.fitset.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fitset.common.FieldErrorDetail;
import com.fitset.common.TraceIdHolder;

import java.util.List;

// TODO: traceid 설명 추가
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
