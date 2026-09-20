package com.fitset.dto;

import java.util.List;

public record PaginationResponse<T>(
        List<T> items,
        boolean hasNext
) {
}
