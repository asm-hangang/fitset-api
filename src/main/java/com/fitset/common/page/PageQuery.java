package com.fitset.common.page;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;

public record PageQuery(
        Cursor cursor,
        int limit
) {

    private static final int MIN_LIMIT = 1;
    private static final int MAX_LIMIT = 100;

    public static PageQuery of(String encodedCursor, int limit) {
        if (limit < MIN_LIMIT || limit > MAX_LIMIT) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        return new PageQuery(encodedCursor == null ? null : Cursor.decode(encodedCursor), limit);
    }

    public boolean hasCursor() {
        return cursor != null;
    }
}
