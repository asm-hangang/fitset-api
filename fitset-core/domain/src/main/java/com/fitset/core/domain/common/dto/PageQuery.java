package com.fitset.core.domain.common.dto;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import org.springframework.data.domain.PageRequest;

public record PageQuery(
        int page,
        int limit
) {

    private static final int MIN_PAGE = 0;
    private static final int MIN_LIMIT = 1;
    private static final int MAX_LIMIT = 100;

    public static PageQuery of(int page, int limit) {
        verifyRange(page, limit);
        return new PageQuery(page, limit);
    }

    private static void verifyRange(int page, int limit) {
        if (page < MIN_PAGE || limit < MIN_LIMIT || limit > MAX_LIMIT) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }

    public long offset() {
        return (long) page * limit;
    }

    public int firstRank() {
        return page * limit + 1;
    }

    public PageRequest toPageRequest() {
        return PageRequest.of(page, limit);
    }
}
