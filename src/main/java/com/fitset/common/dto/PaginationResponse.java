package com.fitset.common.dto;

import com.fitset.common.page.PageSlice;

import java.util.List;

public record PaginationResponse<T>(
        List<T> items,
        boolean hasNext
) {

    public static <T> PaginationResponse<T> of(PageSlice<T> slice) {
        return new PaginationResponse<>(slice.items(), slice.hasNext());
    }
}
