package com.fitset.admin.stats.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.core.domain.auth.repository.UserRepository;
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
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminGetDashboardUseCaseTest {

    @Mock
    ServiceMetricsQueryDslRepository serviceMetricsQueryDslRepository;

    @Mock
    UserRepository userRepository;

    @Mock
    WorkoutRepository workoutRepository;

    @Mock
    FeedRepository feedRepository;

    @Mock
    ReportRepository reportRepository;

    @InjectMocks
    AdminGetDashboardUseCase adminGetDashboardUseCase;

    private final List<LocalDate> dates = MetricsPeriod.recentDaysUntil(Instant.now()).dates();

    @Nested
    class 대시보드는_일별_추이와_오늘_및_최근_7일_수치를_만든다 {

        @Test
        void 기록이_없는_날은_0으로_채워_30일을_모두_담는다() {
            // given
            given(serviceMetricsQueryDslRepository.findDailySignups(any()))
                    .willReturn(List.of(new DailySignup(dates.get(13), 2)));
            given(serviceMetricsQueryDslRepository.findDailyWorkouts(any())).willReturn(List.of());

            // when
            AdminGetDashboardUseCase.Output response = adminGetDashboardUseCase.execute();

            // then
            assertThat(response.daily()).hasSize(30);
            assertThat(response.daily().get(13))
                    .isEqualTo(new AdminGetDashboardUseCase.Output.Daily(dates.get(13), 2, 0, 0));
            assertThat(response.daily().getFirst().signupCount()).isZero();
        }

        @Test
        void 오늘은_마지막_날_최근_7일은_오늘_포함_7일의_합이다() {
            // given
            given(serviceMetricsQueryDslRepository.findDailySignups(any())).willReturn(List.of(
                    new DailySignup(dates.get(22), 5),
                    new DailySignup(dates.get(23), 2),
                    new DailySignup(dates.getLast(), 3)));
            given(serviceMetricsQueryDslRepository.findDailyWorkouts(any()))
                    .willReturn(List.of(new DailyWorkout(dates.getLast(), 8, 6)));
            given(userRepository.count()).willReturn(100L);

            // when
            AdminGetDashboardUseCase.Output response = adminGetDashboardUseCase.execute();

            // then
            assertThat(response.todaySignupCount()).isEqualTo(3);
            assertThat(response.weekSignupCount()).isEqualTo(5);
            assertThat(response.todayWorkoutCount()).isEqualTo(8);
            assertThat(response.todayWorkoutUserCount()).isEqualTo(6);
            assertThat(response.totalUserCount()).isEqualTo(100);
        }
    }
}
