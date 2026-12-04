package com.fitset.admin.metrics.service;

import com.fitset.admin.metrics.domain.DailyCount;
import com.fitset.admin.metrics.domain.DailyMetrics;
import com.fitset.admin.metrics.domain.DailyWorkout;
import com.fitset.admin.metrics.domain.MetricsPeriod;
import com.fitset.admin.metrics.repository.AdminStatsRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminDashboardService {

    private final AdminStatsRepository adminStatsRepository;

    @Transactional(readOnly = true)
    public DailyMetrics getDailyMetrics(MetricsPeriod period) {
        List<DailyCount> dailySignups = adminStatsRepository.findDailySignupsSince(period.startInclusive());
        List<DailyWorkout> dailyWorkouts = adminStatsRepository.findDailyWorkoutsSince(period.startInclusive());

        return DailyMetrics.of(period, dailySignups, dailyWorkouts);
    }
}
