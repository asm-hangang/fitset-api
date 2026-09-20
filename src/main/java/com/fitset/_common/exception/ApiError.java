package com.fitset._common.exception;

import java.util.List;

public record ApiError(
        String code,
        String message,
        List<FieldErrorDetail> details
) {
}
