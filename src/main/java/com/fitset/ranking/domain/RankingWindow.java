package com.fitset.ranking.domain;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

public record RankingWindow(
        Instant startInclusive,
        Instant endExclusive
) {

    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

    // 모두가 같은 창을 봐야 순위가 비교 가능하므로, 기간은 요청이 고르는 값이 아니라 지금 시각에서 끊는다.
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
