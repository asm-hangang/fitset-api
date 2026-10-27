package com.fitset.admin.stats.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.admin.stats.usecase.output.DailyMetricsOutput;
import com.fitset.core.domain.auth.repository.UserRepository;
import com.fitset.core.domain.report.ReportStatus;
import com.fitset.core.domain.report.repository.ReportRepository;
import com.fitset.core.domain.social.repository.FeedRepository;
import com.fitset.core.domain.stats.DailySignup;
import com.fitset.core.domain.stats.DailyWorkout;
import com.fitset.core.domain.stats.MetricsPeriod;
import com.fitset.core.domain.stats.repository.ServiceMetricsQueryDslRepository;
import com.fitset.core.domain.workout.repository.WorkoutRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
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
            List<DailyMetricsOutput> daily
    ) {

        private static final int WEEK_DAYS = 7;

        public static Output of(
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
            List<DailyMetricsOutput> daily = period.dates().stream()
                    .map(date -> DailyMetricsOutput.of(date, signupByDate.get(date), workoutByDate.get(date)))
                    .toList();
            DailyMetricsOutput today = daily.getLast();

            return new Output(
                    totalUserCount,
                    today.signupCount(),
                    daily.subList(daily.size() - WEEK_DAYS, daily.size()).stream()
                            .mapToLong(DailyMetricsOutput::signupCount)
                            .sum(),
                    totalWorkoutCount,
                    today.workoutCount(),
                    today.workoutUserCount(),
                    totalFeedCount,
                    receivedReportCount,
                    daily);
        }
    }

    public Output execute() {
        MetricsPeriod period = MetricsPeriod.recentDaysUntil(Instant.now());

        return Output.of(
                period,
                userRepository.count(),
                workoutRepository.countByDeletedAtIsNull(),
                feedRepository.count(),
                reportRepository.countByStatus(ReportStatus.RECEIVED),
                serviceMetricsQueryDslRepository.findDailySignups(period),
                serviceMetricsQueryDslRepository.findDailyWorkouts(period));
    }
}
