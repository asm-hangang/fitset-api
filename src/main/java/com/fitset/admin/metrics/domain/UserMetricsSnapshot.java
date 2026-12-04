package com.fitset.admin.metrics.domain;

import java.util.List;
import java.util.UUID;

public record UserMetricsSnapshot(
        MetricsPeriod period,
        DailyCounts dailySignups,
        List<DailyWorkout> dailyWorkouts,
        long activeUserCount,
        long previousActiveUserCount,
        long dailyActiveUserCount,
        long weeklyActiveUserCount,
        long monthlyActiveUserCount,
        SignupFunnel funnel,
        List<ProviderCount> providers,
        ProfileSegments profileSegments,
        List<UserWorkoutStat> topUsers) {

    public List<UUID> topUserIds() {
        return topUsers.stream().map(UserWorkoutStat::userId).toList();
    }
}
