package com.fitset.internal.service;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/**
 * 시계열 조회 3종이 공유하는 from·to·limit 규칙. 날짜는 UTC 기준이며 to 는 그날 전체를 포함한다.
 *
 * @param fromInclusive 조회 시작 시각(포함)
 * @param toExclusive 조회 종료 다음날 0시(제외) — to 당일 기록까지 걸리도록 하루를 더한다
 * @param limit 최대 반환 행 수
 */
record InternalPeriod(Instant fromInclusive, Instant toExclusive, int limit) {

    private static final int DEFAULT_RANGE_DAYS = 180;

    static InternalPeriod of(LocalDate from, LocalDate to, Integer limit, int defaultLimit, int maxLimit) {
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
