package com.fitset.core.infra.web;

import java.util.List;

public record ApiError(
        String code,
        String message,
        List<FieldErrorDetail> details
) {
}
