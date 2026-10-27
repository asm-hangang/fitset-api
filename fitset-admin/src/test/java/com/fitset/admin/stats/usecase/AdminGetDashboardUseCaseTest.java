package com.fitset.admin.stats.usecase;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.admin.stats.usecase.output.DailyMetricsOutput;
import com.fitset.core.domain.stats.DailySignup;
import com.fitset.core.domain.stats.DailyWorkout;
import com.fitset.core.domain.stats.MetricsPeriod;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class AdminGetDashboardUseCaseTest {

    private static final MetricsPeriod PERIOD = MetricsPeriod.recentDaysUntil(Instant.parse("2026-10-01T03:00:00Z"));

    @Nested
    class 대시보드는_일별_추이와_오늘_및_최근_7일_수치를_만든다 {

        @Test
        void 기록이_없는_날은_0으로_채워_30일을_모두_담는다() {
            // when
            AdminGetDashboardUseCase.Output response = AdminGetDashboardUseCase.Output.of(
                    PERIOD, 0, 0, 0, 0,
                    List.of(new DailySignup(LocalDate.parse("2026-09-15"), 2)),
                    List.of());

            // then
            assertThat(response.daily()).hasSize(30);
            assertThat(response.daily().get(13))
                    .isEqualTo(new DailyMetricsOutput(LocalDate.parse("2026-09-15"), 2, 0, 0));
            assertThat(response.daily().getFirst().signupCount()).isZero();
        }

        @Test
        void 오늘은_마지막_날_최근_7일은_오늘_포함_7일의_합이다() {
            // when
            AdminGetDashboardUseCase.Output response = AdminGetDashboardUseCase.Output.of(
                    PERIOD, 100, 500, 40, 3,
                    List.of(
                            new DailySignup(LocalDate.parse("2026-09-24"), 5),
                            new DailySignup(LocalDate.parse("2026-09-25"), 2),
                            new DailySignup(LocalDate.parse("2026-10-01"), 3)),
                    List.of(new DailyWorkout(LocalDate.parse("2026-10-01"), 8, 6)));

            // then
            assertThat(response.todaySignupCount()).isEqualTo(3);
            assertThat(response.weekSignupCount()).isEqualTo(5);
            assertThat(response.todayWorkoutCount()).isEqualTo(8);
            assertThat(response.todayWorkoutUserCount()).isEqualTo(6);
            assertThat(response.totalUserCount()).isEqualTo(100);
        }
    }
}
