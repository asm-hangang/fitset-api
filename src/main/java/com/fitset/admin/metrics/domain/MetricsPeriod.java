package com.fitset.admin.metrics.domain;

import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

public record MetricsPeriod(
        LocalDate startDate,
        LocalDate endDate
) {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final int DEFAULT_DAYS = 30;
    private static final int MAX_DAYS = 180;

    public static MetricsPeriod recentDaysUntil(Instant now) {
        return recentDaysUntil(now, DEFAULT_DAYS);
    }

    public static MetricsPeriod recentDaysUntil(Instant now, int days) {
        if (days < 1 || days > MAX_DAYS) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
        LocalDate today = LocalDate.ofInstant(now, KST);
        return new MetricsPeriod(today.minusDays(days - 1), today);
    }

    public static MetricsPeriod between(LocalDate startDate, LocalDate endDate) {
        if (startDate.isAfter(endDate) || ChronoUnit.DAYS.between(startDate, endDate) >= MAX_DAYS) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
        return new MetricsPeriod(startDate, endDate);
    }

    public MetricsPeriod previous() {
        return new MetricsPeriod(startDate.minusDays(days()), startDate.minusDays(1));
    }

    public int days() {
        return (int) ChronoUnit.DAYS.between(startDate, endDate) + 1;
    }

    public Instant startInclusive() {
        return startDate.atStartOfDay(KST).toInstant();
    }

    public Instant endExclusive() {
        return endDate.plusDays(1).atStartOfDay(KST).toInstant();
    }

    public List<LocalDate> dates() {
        return startDate.datesUntil(endDate.plusDays(1)).toList();
    }

    public boolean contains(LocalDate date) {
        return !date.isBefore(startDate) && !date.isAfter(endDate);
    }
}
