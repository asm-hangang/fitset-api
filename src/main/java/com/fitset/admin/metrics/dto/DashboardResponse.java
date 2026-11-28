package com.fitset.admin.metrics.dto;

import com.fitset.admin.metrics.domain.DailyMetric;
import com.fitset.admin.metrics.domain.DailyMetrics;
import java.time.LocalDate;
import java.util.List;

public record DashboardResponse(
        long totalUserCount,
        long todaySignupCount,
        long weekSignupCount,
        long totalWorkoutCount,
        long todayWorkoutCount,
        long todayWorkoutUserCount,
        long totalFeedCount,
        long receivedReportCount,
        List<DailyResponse> daily
) {

    public record DailyResponse(
            LocalDate date,
            long signupCount,
            long workoutCount,
            long workoutUserCount
    ) {
    }

    public static DashboardResponse of(
            long totalUserCount,
            long totalWorkoutCount,
            long totalFeedCount,
            long receivedReportCount,
            DailyMetrics dailyMetrics
    ) {
        DailyMetric today = dailyMetrics.today();

        return new DashboardResponse(
                totalUserCount,
                today.signupCount(),
                dailyMetrics.recentWeekSignupCount(),
                totalWorkoutCount,
                today.workoutCount(),
                today.workoutUserCount(),
                totalFeedCount,
                receivedReportCount,
                dailyMetrics.values().stream()
                        .map(metric -> new DailyResponse(
                                metric.date(), metric.signupCount(), metric.workoutCount(), metric.workoutUserCount()))
                        .toList());
    }
}
