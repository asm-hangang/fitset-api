package com.fitset.admin.service;

import com.fitset.admin.domain.DailyMetrics;
import com.fitset.admin.domain.DailySignup;
import com.fitset.admin.domain.DailyWorkout;
import com.fitset.admin.domain.MetricsPeriod;
import com.fitset.admin.dto.DashboardResponse;
import com.fitset.admin.repository.AdminStatsRepository;
import com.fitset.domain.auth.account.UserRepository;
import com.fitset.domain.report.ReportRepository;
import com.fitset.domain.report.ReportStatus;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.training.workout.repository.WorkoutRepository;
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

        List<DailySignup> dailySignups = adminStatsRepository.findDailySignupsSince(period.startInclusive());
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
