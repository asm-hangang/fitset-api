package com.fitset.stats.domain;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

public record StatsPeriod(
        LocalDate from,
        LocalDate to
) {

    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

    public StatsPeriod {
        if (from.isAfter(to)) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
    }

    public StatsPeriod(String from, String to) {
        this(parse(from), parse(to));
    }

    private static LocalDate parse(String date) {
        if (date == null) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        try {
            return LocalDate.parse(date);
        } catch (DateTimeParseException e) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
    }

    public Instant startInclusive() {
        return from.atStartOfDay(ZONE).toInstant();
    }

    public Instant endExclusive() {
        return to.plusDays(1).atStartOfDay(ZONE).toInstant();
    }
}
