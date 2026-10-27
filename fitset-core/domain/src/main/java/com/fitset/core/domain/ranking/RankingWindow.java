package com.fitset.core.domain.ranking;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

public record RankingWindow(
        Instant startInclusive,
        Instant endExclusive
) {

    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

    public static RankingWindow of(RankingPeriod period, Instant now) {
        LocalDate today = LocalDate.ofInstant(now, ZONE);
        LocalDate from = switch (period) {
            case WEEKLY -> today.with(DayOfWeek.MONDAY);
            case MONTHLY -> today.withDayOfMonth(1);
        };
        LocalDate to = switch (period) {
            case WEEKLY -> from.plusWeeks(1);
            case MONTHLY -> from.plusMonths(1);
        };

        return new RankingWindow(atStartOfDay(from), atStartOfDay(to));
    }

    private static Instant atStartOfDay(LocalDate date) {
        return date.atStartOfDay(ZONE).toInstant();
    }
}
