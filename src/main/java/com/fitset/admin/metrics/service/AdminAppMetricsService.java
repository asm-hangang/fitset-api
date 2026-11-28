package com.fitset.admin.metrics.service;

import com.fitset.admin.metrics.domain.MetricsPeriod;
import com.fitset.admin.metrics.dto.AppMetricsResponse;
import com.fitset.global.infra.analytics.AppAnalyticsClient;
import com.fitset.global.infra.analytics.AppUsage;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AdminAppMetricsService {

    private final AppAnalyticsClient appAnalyticsClient;

    public AppMetricsResponse getAppMetrics(int days) {
        MetricsPeriod period = MetricsPeriod.recentDaysUntil(Instant.now(), days);

        AppUsage usage = appAnalyticsClient.fetchUsage(
                period.startDate(), period.endDate(), period.previous().startDate());

        return AppMetricsResponse.of(period, usage);
    }
}
