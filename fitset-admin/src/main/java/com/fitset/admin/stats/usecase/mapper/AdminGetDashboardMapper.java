package com.fitset.admin.stats.usecase.mapper;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.admin.stats.usecase.AdminGetDashboardUseCase.Output;
import com.fitset.core.domain.stats.DailySignup;
import com.fitset.core.domain.stats.DailyWorkout;
import com.fitset.core.domain.stats.MetricsPeriod;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class AdminGetDashboardMapper {

    private static final int WEEK_DAYS = 7;

    private AdminGetDashboardMapper() {
    }

    public static Output toOutput(
            MetricsPeriod period,
            long totalUserCount,
            long totalWorkoutCount,
            long totalFeedCount,
            long receivedReportCount,
            List<DailySignup> dailySignups,
            List<DailyWorkout> dailyWorkouts
    ) {
        Map<LocalDate, DailySignup> signupByDate = dailySignups.stream().collect(toMap(DailySignup::date, identity()));
        Map<LocalDate, DailyWorkout> workoutByDate = dailyWorkouts.stream().collect(toMap(DailyWorkout::date, identity()));
        List<Output.Daily> daily = period.dates().stream()
                .map(date -> new Output.Daily(
                        date,
                        Optional.ofNullable(signupByDate.get(date)).map(DailySignup::signupCount).orElse(0L),
                        Optional.ofNullable(workoutByDate.get(date)).map(DailyWorkout::workoutCount).orElse(0L),
                        Optional.ofNullable(workoutByDate.get(date)).map(DailyWorkout::userCount).orElse(0L)))
                .toList();
        Output.Daily today = daily.getLast();

        return new Output(
                totalUserCount,
                today.signupCount(),
                daily.subList(daily.size() - WEEK_DAYS, daily.size()).stream()
                        .mapToLong(Output.Daily::signupCount)
                        .sum(),
                totalWorkoutCount,
                today.workoutCount(),
                today.workoutUserCount(),
                totalFeedCount,
                receivedReportCount,
                daily);
    }
}
