package com.fitset.stats.service;

import com.fitset.admin.dto.AdminDashboardResponse;
import com.fitset.auth.repository.UserRepository;
import com.fitset.report.domain.ReportStatus;
import com.fitset.report.repository.ReportRepository;
import com.fitset.social.repository.FeedRepository;
import com.fitset.stats.dao.ServiceMetricsDao;
import com.fitset.stats.domain.MetricsPeriod;
import com.fitset.workout.repository.WorkoutRepository;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ServiceMetricsService {

    private final ServiceMetricsDao serviceMetricsDao;
    private final UserRepository userRepository;
    private final WorkoutRepository workoutRepository;
    private final FeedRepository feedRepository;
    private final ReportRepository reportRepository;

    public AdminDashboardResponse getDashboard() {
        MetricsPeriod period = MetricsPeriod.recentDaysUntil(Instant.now());

        return AdminDashboardResponse.of(
                period,
                userRepository.count(),
                workoutRepository.countByDeletedAtIsNull(),
                feedRepository.count(),
                reportRepository.countByStatus(ReportStatus.RECEIVED),
                serviceMetricsDao.findDailySignups(period),
                serviceMetricsDao.findDailyWorkouts(period));
    }
}
