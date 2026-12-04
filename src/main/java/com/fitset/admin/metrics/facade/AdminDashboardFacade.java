package com.fitset.admin.metrics.facade;

import com.fitset.admin.metrics.domain.DailyMetrics;
import com.fitset.admin.metrics.domain.MetricsPeriod;
import com.fitset.admin.metrics.dto.DashboardResponse;
import com.fitset.admin.metrics.service.AdminDashboardService;
import com.fitset.core.auth.service.AccountService;
import com.fitset.core.report.domain.ReportStatus;
import com.fitset.core.report.service.ReportService;
import com.fitset.core.social.service.FeedService;
import com.fitset.core.training.service.WorkoutService;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminDashboardFacade {

    private final AdminDashboardService adminDashboardService;
    private final AccountService accountService;
    private final WorkoutService workoutService;
    private final FeedService feedService;
    private final ReportService reportService;

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard() {
        MetricsPeriod period = MetricsPeriod.recentDaysUntil(Instant.now());

        long totalUserCount = accountService.countAll();
        long totalWorkoutCount = workoutService.countAll();
        long totalFeedCount = feedService.countAll();
        long receivedReportCount = reportService.countByStatus(ReportStatus.RECEIVED);
        DailyMetrics dailyMetrics = adminDashboardService.getDailyMetrics(period);

        return DashboardResponse.of(
                totalUserCount, totalWorkoutCount, totalFeedCount, receivedReportCount, dailyMetrics);
    }
}
