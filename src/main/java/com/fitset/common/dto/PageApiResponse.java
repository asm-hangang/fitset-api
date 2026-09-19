package com.fitset.common.dto;

import com.fitset.common.page.PageSlice;

import java.util.List;

public record PageApiResponse<T>(
        List<T> items,
        InnerPage page
) {

    public static <T> PageApiResponse<T> of(PageSlice<T> slice) {
        return new PageApiResponse<>(slice.items(), new InnerPage(slice.hasNext()));
    }

    public record InnerPage(
            boolean hasNext
    ) {
    }
}
