package com.fitset.common.response;

import org.springframework.validation.FieldError;

/**
 * 검증 실패 시 필드별 사유. {@code INVALID_REQUEST} 응답의 {@code details} 항목.
 */
public record FieldErrorDetail(String field, Object value, String reason) {

    public static FieldErrorDetail from(FieldError fieldError) {
        return new FieldErrorDetail(
                fieldError.getField(), fieldError.getRejectedValue(), fieldError.getDefaultMessage());
    }
}
