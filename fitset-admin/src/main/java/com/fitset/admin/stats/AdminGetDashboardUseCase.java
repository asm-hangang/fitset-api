package com.fitset.admin.stats;

import com.fitset.core.domain.auth.account.UserRepository;
import com.fitset.core.domain.report.ReportRepository;
import com.fitset.core.domain.report.ReportStatus;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.stats.DailyMetric;
import com.fitset.core.domain.stats.DailyMetrics;
import com.fitset.core.domain.stats.DailySignup;
import com.fitset.core.domain.stats.DailyWorkout;
import com.fitset.core.domain.stats.MetricsPeriod;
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

        List<DailySignup> dailySignups = userRepository.findDailySignupsSince(period.startInclusive());
        List<DailyWorkout> dailyWorkouts = workoutRepository.findDailyWorkoutsSince(period.startInclusive());
        DailyMetrics dailyMetrics = DailyMetrics.of(period, dailySignups, dailyWorkouts);

        return toOutput(
                totalUserCount,
                totalWorkoutCount,
                totalFeedCount,
                receivedReportCount,
                dailyMetrics);
    }

    private Output toOutput(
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
