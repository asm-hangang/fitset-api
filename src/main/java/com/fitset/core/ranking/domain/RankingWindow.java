package com.fitset.core.ranking.domain;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;

public record RankingWindow(Instant startInclusive, Instant endExclusive) {

    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

    public static RankingWindow of(RankingPeriod period, Instant now) {
        LocalDate today = LocalDate.ofInstant(now, ZONE);
        LocalDate from =
                switch (period) {
                    case WEEKLY -> today.with(DayOfWeek.MONDAY);
                    case MONTHLY -> today.withDayOfMonth(1);
                };
        LocalDate to =
                switch (period) {
                    case WEEKLY -> from.plusWeeks(1);
                    case MONTHLY -> from.plusMonths(1);
                };

        return new RankingWindow(atStartOfDay(from), atStartOfDay(to));
    }

    public static List<RankingWindow> allOf(Instant now) {
        return Arrays.stream(RankingPeriod.values())
                .map(period -> of(period, now))
                .toList();
    }

    private static Instant atStartOfDay(LocalDate date) {
        return date.atStartOfDay(ZONE).toInstant();
    }
}
