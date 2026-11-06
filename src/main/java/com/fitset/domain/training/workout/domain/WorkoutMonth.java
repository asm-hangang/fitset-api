package com.fitset.domain.training.workout.domain;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;

public record WorkoutMonth(
        Instant startInclusive,
        Instant endExclusive
) {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    public static WorkoutMonth of(YearMonth yearMonth) {
        return new WorkoutMonth(firstMomentOf(yearMonth), firstMomentOf(yearMonth.plusMonths(1)));
    }

    private static Instant firstMomentOf(YearMonth yearMonth) {
        return yearMonth.atDay(1).atStartOfDay(KST).toInstant();
    }
}
