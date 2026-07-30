package com.fitset.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fitset.common.web.TraceIdHolder;
import java.util.List;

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
