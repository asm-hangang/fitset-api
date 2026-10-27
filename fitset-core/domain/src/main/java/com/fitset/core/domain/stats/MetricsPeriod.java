package com.fitset.core.domain.stats;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

public record MetricsPeriod(
        LocalDate startDate,
        LocalDate endDate
) {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final int DAYS = 30;

    public static MetricsPeriod recentDaysUntil(Instant now) {
        LocalDate today = LocalDate.ofInstant(now, KST);
        return new MetricsPeriod(today.minusDays(DAYS - 1), today);
    }

    public Instant startInclusive() {
        return startDate.atStartOfDay(KST).toInstant();
    }

    public List<LocalDate> dates() {
        return startDate.datesUntil(endDate.plusDays(1)).toList();
    }
}
