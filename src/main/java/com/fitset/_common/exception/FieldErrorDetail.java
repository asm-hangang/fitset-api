package com.fitset._common.exception;

import org.springframework.validation.FieldError;

public record FieldErrorDetail(
        String field,
        Object value,
        String reason
) {

    public static FieldErrorDetail of(String field, Object value, String reason) {
        return new FieldErrorDetail(field, value, reason);
    }

    public static FieldErrorDetail from(FieldError fieldError) {
        return new FieldErrorDetail(
                fieldError.getField(), fieldError.getRejectedValue(), fieldError.getDefaultMessage());
    }
}
