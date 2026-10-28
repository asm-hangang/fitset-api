package com.fitset.core.infra.web;

import org.jspecify.annotations.Nullable;
import org.springframework.validation.FieldError;

public record FieldErrorDetail(
        String field,
        @Nullable Object value,
        @Nullable String reason
) {

    public static FieldErrorDetail of(String field, @Nullable Object value, String reason) {
        return new FieldErrorDetail(field, value, reason);
    }

    public static FieldErrorDetail from(FieldError fieldError) {
        return new FieldErrorDetail(
                fieldError.getField(), fieldError.getRejectedValue(), fieldError.getDefaultMessage());
    }
}
