package com.fitset.admin.metrics.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("일별 지표")
class DailyMetricsTest {

    private final MetricsPeriod period = MetricsPeriod.recentDaysUntil(Instant.parse("2026-07-03T09:00:00Z"));
    private final List<LocalDate> dates = period.dates();

    @Nested
    @DisplayName("기간의 지표를 만들 때")
    class Of {

        @Test
        @DisplayName("기록이 없는 날은 0 으로 채운다")
        void fillsZeroForDaysWithoutRecords() {
            DailyMetrics metrics = DailyMetrics.of(
                    period,
                    List.of(new DailyCount(dates.get(13), 2)),
                    List.of(new DailyWorkout(dates.get(13), 4, 3, 0, BigDecimal.ZERO)));

            assertThat(metrics.values()).hasSize(30);
            assertThat(metrics.values().get(13)).isEqualTo(new DailyMetric(dates.get(13), 2, 4, 3));
            assertThat(metrics.values().getFirst()).isEqualTo(new DailyMetric(dates.getFirst(), 0, 0, 0));
        }
    }

    @Nested
    @DisplayName("오늘과 최근 7일을 답할 때")
    class TodayAndRecentWeek {

        private final DailyMetrics metrics = DailyMetrics.of(
                period,
                List.of(
                        new DailyCount(dates.get(22), 5),
                        new DailyCount(dates.get(23), 2),
                        new DailyCount(dates.getLast(), 3)),
                List.of(new DailyWorkout(dates.getLast(), 8, 6, 0, BigDecimal.ZERO)));

        @Test
        @DisplayName("오늘은 기간의 마지막 날이다")
        void todayIsLastDayOfPeriod() {
            assertThat(metrics.today()).isEqualTo(new DailyMetric(dates.getLast(), 3, 8, 6));
        }

        @Test
        @DisplayName("최근 7일 가입 수는 오늘을 포함한 7일의 합이다")
        void recentWeekSignupSumsSevenDaysIncludingToday() {
            assertThat(metrics.recentWeekSignupCount()).isEqualTo(5);
        }
    }
}
