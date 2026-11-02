package com.fitset.global.common;

import java.util.List;

public record PaginationResponse<T>(
        List<T> items,
        boolean hasNext
) {
}
