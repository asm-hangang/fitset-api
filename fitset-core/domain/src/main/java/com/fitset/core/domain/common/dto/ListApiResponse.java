package com.fitset.core.domain.common.dto;

import java.util.List;

public record ListApiResponse<T>(List<T> items) {

    public static <T> ListApiResponse<T> of(List<T> items) {
        return new ListApiResponse<>(items);
    }
}
