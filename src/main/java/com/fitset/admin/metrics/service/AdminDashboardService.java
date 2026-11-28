package com.fitset.admin.metrics.service;

import com.fitset.admin.metrics.domain.DailyCount;
import com.fitset.admin.metrics.domain.DailyMetrics;
import com.fitset.admin.metrics.domain.DailyWorkout;
import com.fitset.admin.metrics.domain.MetricsPeriod;
import com.fitset.admin.metrics.dto.DashboardResponse;
import com.fitset.admin.metrics.repository.AdminStatsRepository;
import com.fitset.core.auth.repository.UserRepository;
import com.fitset.core.report.domain.ReportStatus;
import com.fitset.core.report.repository.ReportRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.training.repository.WorkoutRepository;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminDashboardService {

    private final UserRepository userRepository;
    private final WorkoutRepository workoutRepository;
    private final FeedRepository feedRepository;
    private final ReportRepository reportRepository;
    private final AdminStatsRepository adminStatsRepository;

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard() {
        MetricsPeriod period = MetricsPeriod.recentDaysUntil(Instant.now());

        long totalUserCount = userRepository.count();
        long totalWorkoutCount = workoutRepository.countByDeletedAtIsNull();
        long totalFeedCount = feedRepository.count();
        long receivedReportCount = reportRepository.countByStatus(ReportStatus.RECEIVED);

        List<DailyCount> dailySignups = adminStatsRepository.findDailySignupsSince(period.startInclusive());
        List<DailyWorkout> dailyWorkouts = adminStatsRepository.findDailyWorkoutsSince(period.startInclusive());
        DailyMetrics dailyMetrics = DailyMetrics.of(period, dailySignups, dailyWorkouts);

        return DashboardResponse.of(
                totalUserCount,
                totalWorkoutCount,
                totalFeedCount,
                receivedReportCount,
                dailyMetrics);
    }
}
