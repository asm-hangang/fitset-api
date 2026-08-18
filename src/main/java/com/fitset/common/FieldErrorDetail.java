package com.fitset.common;

import org.springframework.validation.FieldError;

public record FieldErrorDetail(
        String field,
        Object value,
        String reason
) {

    public static FieldErrorDetail from(FieldError fieldError) {
        return new FieldErrorDetail(
                fieldError.getField(), fieldError.getRejectedValue(), fieldError.getDefaultMessage());
    }
}
