package com.fitset.stats.domain;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

public record StatsPeriod(
        LocalDate from,
        LocalDate to
) {

    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

    public StatsPeriod {
        if (from.isAfter(to)) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }

    public Instant startInclusive() {
        return from.atStartOfDay(ZONE).toInstant();
    }

    public Instant endExclusive() {
        return to.plusDays(1).atStartOfDay(ZONE).toInstant();
    }
}
