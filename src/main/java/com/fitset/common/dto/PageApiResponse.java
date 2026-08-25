package com.fitset.common.dto;

import com.fitset.common.page.CursorSlice;

import java.util.List;

public record PageApiResponse<T>(
        List<T> items,
        InnerPage page
) {

    public static <T> PageApiResponse<T> of(CursorSlice<T> slice) {
        return new PageApiResponse<>(slice.items(), new InnerPage(slice.hasNext(), slice.lastCursor()));
    }

    public record InnerPage(
            boolean hasNext,
            String lastCursor
    ) {
    }
}
