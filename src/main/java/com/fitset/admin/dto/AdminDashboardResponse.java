package com.fitset.admin.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.stats.domain.DailySignup;
import com.fitset.stats.domain.DailyWorkout;
import com.fitset.stats.domain.MetricsPeriod;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record AdminDashboardResponse(
        long totalUserCount,
        long todaySignupCount,
        long weekSignupCount,
        long totalWorkoutCount,
        long todayWorkoutCount,
        long todayWorkoutUserCount,
        long totalFeedCount,
        long receivedReportCount,
        List<InnerDailyResponse> daily
) {

    private static final int WEEK_DAYS = 7;

    public static AdminDashboardResponse of(
            MetricsPeriod period,
            long totalUserCount,
            long totalWorkoutCount,
            long totalFeedCount,
            long receivedReportCount,
            List<DailySignup> dailySignups,
            List<DailyWorkout> dailyWorkouts
    ) {
        Map<LocalDate, DailySignup> signupByDate = dailySignups.stream()
                .collect(toMap(DailySignup::date, identity()));
        Map<LocalDate, DailyWorkout> workoutByDate = dailyWorkouts.stream()
                .collect(toMap(DailyWorkout::date, identity()));
        List<InnerDailyResponse> daily = period.dates().stream()
                .map(date -> InnerDailyResponse.of(date, signupByDate.get(date), workoutByDate.get(date)))
                .toList();
        InnerDailyResponse today = daily.getLast();

        return new AdminDashboardResponse(
                totalUserCount,
                today.signupCount(),
                daily.subList(daily.size() - WEEK_DAYS, daily.size()).stream()
                        .mapToLong(InnerDailyResponse::signupCount)
                        .sum(),
                totalWorkoutCount,
                today.workoutCount(),
                today.workoutUserCount(),
                totalFeedCount,
                receivedReportCount,
                daily);
    }

    public record InnerDailyResponse(
            LocalDate date,
            long signupCount,
            long workoutCount,
            long workoutUserCount
    ) {

        public static InnerDailyResponse of(LocalDate date, DailySignup signup, DailyWorkout workout) {
            return new InnerDailyResponse(
                    date,
                    signup == null ? 0 : signup.signupCount(),
                    workout == null ? 0 : workout.workoutCount(),
                    workout == null ? 0 : workout.userCount());
        }
    }
}
