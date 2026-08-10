package com.fitset.common.support;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/**
 * 시계열 조회 3종이 공유하는 from·to·limit 규칙. 날짜는 UTC 로 해석한다.
 *
 * @param toExclusive to 당일 기록까지 걸리도록 하루를 더한 값이다
 */
public record InternalPeriod(Instant fromInclusive, Instant toExclusive, int limit) {

    private static final int DEFAULT_RANGE_DAYS = 180;

    public static InternalPeriod of(LocalDate from, LocalDate to, Integer limit, int defaultLimit, int maxLimit) {
        LocalDate toDate = to == null ? LocalDate.now(ZoneOffset.UTC) : to;
        LocalDate fromDate = from == null ? toDate.minusDays(DEFAULT_RANGE_DAYS) : from;
        int resolvedLimit = limit == null ? defaultLimit : limit;

        if (fromDate.isAfter(toDate) || resolvedLimit < 1 || resolvedLimit > maxLimit) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        return new InternalPeriod(
                fromDate.atStartOfDay(ZoneOffset.UTC).toInstant(),
                toDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant(),
                resolvedLimit);
    }
}
