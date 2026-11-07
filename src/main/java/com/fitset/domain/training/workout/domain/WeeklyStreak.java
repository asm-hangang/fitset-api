package com.fitset.domain.training.workout.domain;

import static java.util.stream.Collectors.toUnmodifiableSet;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

public record WeeklyStreak(int weeks) {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    public static WeeklyStreak of(List<Instant> workoutStartedAts, Instant now) {
        Set<LocalDate> workoutWeeks = workoutStartedAts.stream()
                .map(WeeklyStreak::weekOf)
                .collect(toUnmodifiableSet());
        LocalDate week = weekOf(now);
        if (!workoutWeeks.contains(week)) {
            week = week.minusWeeks(1);
        }

        int weeks = 0;
        while (workoutWeeks.contains(week)) {
            weeks++;
            week = week.minusWeeks(1);
        }
        return new WeeklyStreak(weeks);
    }

    private static LocalDate weekOf(Instant instant) {
        return LocalDate.ofInstant(instant, KST).with(DayOfWeek.MONDAY);
    }
}
