package com.fitset.admin.metrics.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.admin.metrics.domain.DailyCount;
import com.fitset.admin.metrics.domain.DailyMetrics;
import com.fitset.admin.metrics.domain.DailyWorkout;
import com.fitset.admin.metrics.domain.MetricsPeriod;
import com.fitset.admin.metrics.dto.DashboardResponse;
import com.fitset.admin.metrics.service.AdminDashboardService;
import com.fitset.core.auth.service.AccountService;
import com.fitset.core.report.domain.ReportStatus;
import com.fitset.core.report.service.ReportService;
import com.fitset.core.social.service.FeedService;
import com.fitset.core.training.service.WorkoutService;
import java.math.BigDecimal;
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
@DisplayName("관리자 대시보드 파사드")
class AdminDashboardFacadeTest {

    @Mock
    AdminDashboardService adminDashboardService;

    @Mock
    AccountService accountService;

    @Mock
    WorkoutService workoutService;

    @Mock
    FeedService feedService;

    @Mock
    ReportService reportService;

    @InjectMocks
    AdminDashboardFacade adminDashboardFacade;

    @Nested
    @DisplayName("대시보드를 조회할 때")
    class GetDashboard {

        @Test
        @DisplayName("전체 수와 일별 지표의 오늘·최근 7일 값을 모아 준다")
        void assemblesTotalsAndDailyMetrics() {
            MetricsPeriod period = MetricsPeriod.recentDaysUntil(Instant.now());
            List<LocalDate> dates = period.dates();
            DailyMetrics dailyMetrics = DailyMetrics.of(
                    period,
                    List.of(
                            new DailyCount(dates.get(22), 5),
                            new DailyCount(dates.get(23), 2),
                            new DailyCount(dates.getLast(), 3)),
                    List.of(new DailyWorkout(dates.getLast(), 8, 6, 0, BigDecimal.ZERO)));
            given(adminDashboardService.getDailyMetrics(any())).willReturn(dailyMetrics);
            given(accountService.countAll()).willReturn(100L);
            given(workoutService.countAll()).willReturn(500L);
            given(feedService.countAll()).willReturn(200L);
            given(reportService.countByStatus(ReportStatus.RECEIVED)).willReturn(4L);

            DashboardResponse response = adminDashboardFacade.getDashboard();

            assertThat(response.todaySignupCount()).isEqualTo(3);
            assertThat(response.weekSignupCount()).isEqualTo(5);
            assertThat(response.todayWorkoutCount()).isEqualTo(8);
            assertThat(response.todayWorkoutUserCount()).isEqualTo(6);
            assertThat(response.totalUserCount()).isEqualTo(100);
            assertThat(response.totalWorkoutCount()).isEqualTo(500);
            assertThat(response.totalFeedCount()).isEqualTo(200);
            assertThat(response.receivedReportCount()).isEqualTo(4);
            assertThat(response.daily()).hasSize(30);
        }
    }
}
