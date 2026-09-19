package com.fitset.common.page;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Slice;

public record PageSlice<T>(
        List<T> items,
        boolean hasNext
) {

    public static <T> PageSlice<T> of(Slice<T> slice) {
        return new PageSlice<>(slice.getContent(), slice.hasNext());
    }

    public <R> PageSlice<R> map(Function<T, R> mapper) {
        return new PageSlice<>(items.stream().map(mapper).toList(), hasNext);
    }
}
