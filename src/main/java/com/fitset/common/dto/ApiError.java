package com.fitset.common.dto;

import com.fitset.common.FieldErrorDetail;

import java.util.List;

public record ApiError(
        String code,
        String message,
        List<FieldErrorDetail> details
) {
}
