package com.fitset.global.exception.handler;

import static java.util.Objects.requireNonNull;

import org.jspecify.annotations.Nullable;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterValidationResult;

public record FieldErrorDetail(String field, @Nullable Object value, @Nullable String reason) {

    public static FieldErrorDetail of(String field, @Nullable Object value, String reason) {
        return new FieldErrorDetail(field, value, reason);
    }

    public static FieldErrorDetail from(FieldError fieldError) {
        return new FieldErrorDetail(
                fieldError.getField(), fieldError.getRejectedValue(), fieldError.getDefaultMessage());
    }

    public static FieldErrorDetail from(ParameterValidationResult result, MessageSourceResolvable error) {
        return new FieldErrorDetail(
                requireNonNull(result.getMethodParameter().getParameterName()),
                result.getArgument(),
                error.getDefaultMessage());
    }
}
