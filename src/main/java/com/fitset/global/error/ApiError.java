package com.fitset.global.error;

import java.util.List;

public record ApiError(
        String code,
        String message,
        List<FieldErrorDetail> details
) {
}
