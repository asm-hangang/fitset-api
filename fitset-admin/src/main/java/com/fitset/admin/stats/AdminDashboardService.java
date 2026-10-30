package com.fitset.admin.stats;

import com.fitset.admin.stats.dto.DashboardResponse;
import com.fitset.core.domain.auth.account.UserRepository;
import com.fitset.core.domain.report.ReportRepository;
import com.fitset.core.domain.report.ReportStatus;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.stats.DailyMetrics;
import com.fitset.core.domain.stats.DailySignup;
import com.fitset.core.domain.stats.DailyWorkout;
import com.fitset.core.domain.stats.MetricsPeriod;
import com.fitset.core.domain.workout.WorkoutRepository;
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

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard() {
        MetricsPeriod period = MetricsPeriod.recentDaysUntil(Instant.now());

        long totalUserCount = userRepository.count();
        long totalWorkoutCount = workoutRepository.countByDeletedAtIsNull();
        long totalFeedCount = feedRepository.count();
        long receivedReportCount = reportRepository.countByStatus(ReportStatus.RECEIVED);

        List<DailySignup> dailySignups = userRepository.findDailySignupsSince(period.startInclusive());
        List<DailyWorkout> dailyWorkouts = workoutRepository.findDailyWorkoutsSince(period.startInclusive());
        DailyMetrics dailyMetrics = DailyMetrics.of(period, dailySignups, dailyWorkouts);

        return DashboardResponse.of(
                totalUserCount,
                totalWorkoutCount,
                totalFeedCount,
                receivedReportCount,
                dailyMetrics);
    }
}
