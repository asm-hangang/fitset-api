package com.fitset.global.common;

import java.util.List;
import java.util.function.Function;

public record PaginationResponse<T>(
        List<T> items,
        boolean hasNext
) {

    public <R> PaginationResponse<R> map(Function<T, R> mapper) {
        return new PaginationResponse<>(items.stream().map(mapper).toList(), hasNext);
    }
}
