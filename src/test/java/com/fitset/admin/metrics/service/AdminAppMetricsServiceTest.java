package com.fitset.admin.metrics.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.admin.metrics.domain.MetricsPeriod;
import com.fitset.admin.metrics.dto.AppMetricsResponse;
import com.fitset.global.infra.analytics.AppAnalyticsClient;
import com.fitset.global.infra.analytics.AppUsage;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("관리자 앱 이용 지표 서비스")
class AdminAppMetricsServiceTest {

    @Mock
    AppAnalyticsClient appAnalyticsClient;

    @InjectMocks
    AdminAppMetricsService adminAppMetricsService;

    @Nested
    @DisplayName("앱 이용 지표를 조회할 때")
    class GetAppMetrics {

        @Test
        @DisplayName("기간의 날마다 값을 채우고 데이터가 있는 마지막 날을 알려 준다")
        void fillsEveryDayAndReportsLatestDataDate() {
            // given
            List<LocalDate> dates =
                    MetricsPeriod.recentDaysUntil(Instant.now(), 7).dates();
            LocalDate yesterday = dates.get(5);
            given(appAnalyticsClient.fetchUsage(any(), any(), any()))
                    .willReturn(new AppUsage(
                            List.of(
                                    new AppUsage.Daily(dates.get(2), 40, 30, 50, 5, 4000),
                                    new AppUsage.Daily(yesterday, 20, 10, 25, 2, 2000)),
                            new AppUsage.Total(55, 40, 75, 7, 6000),
                            AppUsage.Total.EMPTY,
                            List.of(),
                            List.of(),
                            List.of(),
                            List.of(),
                            List.of(new AppUsage.DailyCrash(yesterday, 1, 3, 2)),
                            List.of()));

            // when
            AppMetricsResponse response = adminAppMetricsService.getAppMetrics(7);

            // then
            assertThat(response.daily()).hasSize(7);
            assertThat(response.daily().get(5).activeUserCount()).isEqualTo(20);
            assertThat(response.daily().getLast().activeUserCount()).isZero();
            assertThat(response.latestDataDate()).isEqualTo(yesterday);
            assertThat(response.crashes()).hasSize(7);
            assertThat(response.crashes().get(5).nonFatalCount()).isEqualTo(3);
            assertThat(response.current().activeUserCount()).isEqualTo(55);
        }
    }
}
