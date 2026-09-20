package com.fitset.exception;

import java.util.List;

public record ApiError(
        String code,
        String message,
        List<FieldErrorDetail> details
) {
}
