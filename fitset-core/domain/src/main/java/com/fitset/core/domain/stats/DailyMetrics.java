package com.fitset.core.domain.stats;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

public record DailyMetrics(List<DailyMetric> values) {

    private static final int WEEK_DAYS = 7;

    public DailyMetrics {
        values = List.copyOf(values);
    }

    public static DailyMetrics of(MetricsPeriod period, List<DailySignup> signups, List<DailyWorkout> workouts) {
        Map<LocalDate, DailySignup> signupByDate = signups.stream().collect(toMap(DailySignup::date, identity()));
        Map<LocalDate, DailyWorkout> workoutByDate = workouts.stream().collect(toMap(DailyWorkout::date, identity()));
        List<DailyMetric> metrics = period.dates().stream()
                .map(date -> metricOn(date, signupByDate.get(date), workoutByDate.get(date)))
                .toList();

        return new DailyMetrics(metrics);
    }

    private static DailyMetric metricOn(LocalDate date, @Nullable DailySignup signup, @Nullable DailyWorkout workout) {
        return new DailyMetric(
                date,
                signup == null ? 0 : signup.signupCount(),
                workout == null ? 0 : workout.workoutCount(),
                workout == null ? 0 : workout.userCount());
    }

    public DailyMetric today() {
        return values.getLast();
    }

    public long recentWeekSignupCount() {
        return values.subList(values.size() - WEEK_DAYS, values.size()).stream()
                .mapToLong(DailyMetric::signupCount)
                .sum();
    }
}
