package com.fitset.common.page;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Slice;

public record CursorSlice<T>(
        List<T> items,
        boolean hasNext,
        String lastCursor
) {

    public static <T> CursorSlice<T> of(Slice<T> slice, Function<T, Cursor> cursorOf) {
        List<T> items = slice.getContent();
        String lastCursor = items.isEmpty() ? null : cursorOf.apply(items.getLast()).encode();

        return new CursorSlice<>(items, slice.hasNext(), lastCursor);
    }

    public <R> CursorSlice<R> map(Function<T, R> mapper) {
        return new CursorSlice<>(items.stream().map(mapper).toList(), hasNext, lastCursor);
    }
}
