package com.fitset.admin.stats.usecase.mapper;

import com.fitset.admin.stats.usecase.AdminGetDashboardUseCase.Output;
import com.fitset.core.domain.stats.DailyMetric;
import com.fitset.core.domain.stats.DailyMetrics;

public final class AdminGetDashboardMapper {

    private AdminGetDashboardMapper() {
    }

    public static Output toOutput(
            long totalUserCount,
            long totalWorkoutCount,
            long totalFeedCount,
            long receivedReportCount,
            DailyMetrics dailyMetrics
    ) {
        DailyMetric today = dailyMetrics.today();

        return new Output(
                totalUserCount,
                today.signupCount(),
                dailyMetrics.recentWeekSignupCount(),
                totalWorkoutCount,
                today.workoutCount(),
                today.workoutUserCount(),
                totalFeedCount,
                receivedReportCount,
                dailyMetrics.values().stream()
                        .map(metric -> new Output.Daily(
                                metric.date(), metric.signupCount(), metric.workoutCount(), metric.workoutUserCount()))
                        .toList());
    }
}
