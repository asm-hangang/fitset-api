package com.fitset.admin.stats.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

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
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminGetDashboardUseCase {

    private static final int WEEK_DAYS = 7;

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

    public Output execute() {
        MetricsPeriod period = MetricsPeriod.recentDaysUntil(Instant.now());
        Map<LocalDate, DailySignup> signupByDate = serviceMetricsQueryDslRepository.findDailySignups(period).stream()
                .collect(toMap(DailySignup::date, identity()));
        Map<LocalDate, DailyWorkout> workoutByDate = serviceMetricsQueryDslRepository.findDailyWorkouts(period).stream()
                .collect(toMap(DailyWorkout::date, identity()));
        List<Output.Daily> daily = period.dates().stream()
                .map(date -> new Output.Daily(
                        date,
                        Optional.ofNullable(signupByDate.get(date)).map(DailySignup::signupCount).orElse(0L),
                        Optional.ofNullable(workoutByDate.get(date)).map(DailyWorkout::workoutCount).orElse(0L),
                        Optional.ofNullable(workoutByDate.get(date)).map(DailyWorkout::userCount).orElse(0L)))
                .toList();
        Output.Daily today = daily.getLast();

        return new Output(
                userRepository.count(),
                today.signupCount(),
                daily.subList(daily.size() - WEEK_DAYS, daily.size()).stream()
                        .mapToLong(Output.Daily::signupCount)
                        .sum(),
                workoutRepository.countByDeletedAtIsNull(),
                today.workoutCount(),
                today.workoutUserCount(),
                feedRepository.count(),
                reportRepository.countByStatus(ReportStatus.RECEIVED),
                daily);
    }
}
