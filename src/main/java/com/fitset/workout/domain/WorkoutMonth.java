package com.fitset.workout.domain;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

public record WorkoutMonth(
        YearMonth yearMonth
) {

    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

    public WorkoutMonth(String yearMonth) {
        this(parse(yearMonth));
    }

    private static YearMonth parse(String yearMonth) {
        if (yearMonth == null) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        try {
            return YearMonth.parse(yearMonth);
        } catch (DateTimeParseException e) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
    }

    public static LocalDate dateAt(Instant instant) {
        return LocalDate.ofInstant(instant, ZONE);
    }

    public Instant startInclusive() {
        return yearMonth.atDay(1).atStartOfDay(ZONE).toInstant();
    }

    public Instant endExclusive() {
        return yearMonth.plusMonths(1).atDay(1).atStartOfDay(ZONE).toInstant();
    }
}
