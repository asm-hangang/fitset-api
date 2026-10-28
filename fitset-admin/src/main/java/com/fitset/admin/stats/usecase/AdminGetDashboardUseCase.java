package com.fitset.admin.stats.usecase;

import com.fitset.admin.stats.usecase.mapper.AdminGetDashboardMapper;
import com.fitset.core.domain.auth.account.UserRepository;
import com.fitset.core.domain.report.ReportRepository;
import com.fitset.core.domain.report.ReportStatus;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.stats.DailyMetrics;
import com.fitset.core.domain.stats.DailySignup;
import com.fitset.core.domain.stats.DailyWorkout;
import com.fitset.core.domain.stats.MetricsPeriod;
import com.fitset.core.domain.stats.ServiceMetricsQueryDslRepository;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminGetDashboardUseCase {

    private final ServiceMetricsQueryDslRepository serviceMetricsQueryDslRepository;
    private final UserRepository userRepository;
    private final WorkoutRepository workoutRepository;
    private final FeedRepository feedRepository;
    private final ReportRepository reportRepository;

    public record Output(
            long totalUserCount,
            long todaySignupCount,
            long weekSignupCount,
            long totalWorkoutCount,
            long todayWorkoutCount,
            long todayWorkoutUserCount,
            long totalFeedCount,
            long receivedReportCount,
            List<Daily> daily
    ) {

        public record Daily(
                LocalDate date,
                long signupCount,
                long workoutCount,
                long workoutUserCount
        ) {
        }
    }

    @Transactional(readOnly = true)
    public Output execute() {
        MetricsPeriod period = MetricsPeriod.recentDaysUntil(Instant.now());

        long totalUserCount = userRepository.count();
        long totalWorkoutCount = workoutRepository.countByDeletedAtIsNull();
        long totalFeedCount = feedRepository.count();
        long receivedReportCount = reportRepository.countByStatus(ReportStatus.RECEIVED);

        List<DailySignup> dailySignups = serviceMetricsQueryDslRepository.findDailySignups(period);
        List<DailyWorkout> dailyWorkouts = serviceMetricsQueryDslRepository.findDailyWorkouts(period);
        DailyMetrics dailyMetrics = DailyMetrics.of(period, dailySignups, dailyWorkouts);

        return AdminGetDashboardMapper.toOutput(
                totalUserCount,
                totalWorkoutCount,
                totalFeedCount,
                receivedReportCount,
                dailyMetrics);
    }
}
