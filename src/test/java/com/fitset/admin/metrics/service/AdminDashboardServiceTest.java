package com.fitset.admin.metrics.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.admin.metrics.domain.DailyCount;
import com.fitset.admin.metrics.domain.DailyWorkout;
import com.fitset.admin.metrics.domain.MetricsPeriod;
import com.fitset.admin.metrics.dto.DashboardResponse;
import com.fitset.admin.metrics.repository.AdminStatsRepository;
import com.fitset.core.auth.repository.UserRepository;
import com.fitset.core.report.repository.ReportRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.training.repository.WorkoutRepository;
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
@DisplayName("관리자 대시보드 서비스")
class AdminDashboardServiceTest {

    @Mock
    UserRepository userRepository;

    @Mock
    WorkoutRepository workoutRepository;

    @Mock
    FeedRepository feedRepository;

    @Mock
    ReportRepository reportRepository;

    @Mock
    AdminStatsRepository adminStatsRepository;

    @InjectMocks
    AdminDashboardService adminDashboardService;

    private final List<LocalDate> dates =
            MetricsPeriod.recentDaysUntil(Instant.now()).dates();

    @Nested
    @DisplayName("대시보드를 조회할 때")
    class GetDashboard {

        @Test
        @DisplayName("전체 수와 일별 지표의 오늘·최근 7일 값을 모아 준다")
        void assemblesTotalsAndDailyMetrics() {
            // given
            given(adminStatsRepository.findDailySignupsSince(any()))
                    .willReturn(List.of(
                            new DailyCount(dates.get(22), 5),
                            new DailyCount(dates.get(23), 2),
                            new DailyCount(dates.getLast(), 3)));
            given(adminStatsRepository.findDailyWorkoutsSince(any()))
                    .willReturn(List.of(new DailyWorkout(dates.getLast(), 8, 6, 0, BigDecimal.ZERO)));
            given(userRepository.count()).willReturn(100L);

            // when
            DashboardResponse response = adminDashboardService.getDashboard();

            // then
            assertThat(response.todaySignupCount()).isEqualTo(3);
            assertThat(response.weekSignupCount()).isEqualTo(5);
            assertThat(response.todayWorkoutCount()).isEqualTo(8);
            assertThat(response.todayWorkoutUserCount()).isEqualTo(6);
            assertThat(response.totalUserCount()).isEqualTo(100);
            assertThat(response.daily()).hasSize(30);
        }
    }
}
