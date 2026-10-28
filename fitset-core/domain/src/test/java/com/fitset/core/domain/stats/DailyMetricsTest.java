package com.fitset.core.domain.stats;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class DailyMetricsTest {

    private final MetricsPeriod period = MetricsPeriod.recentDaysUntil(Instant.parse("2026-07-03T09:00:00Z"));
    private final List<LocalDate> dates = period.dates();

    @Nested
    class 기간의_날마다_지표를_하나씩_담는다 {

        @Test
        void 기록이_없는_날은_0으로_채운다() {
            DailyMetrics metrics = DailyMetrics.of(period,
                    List.of(new DailySignup(dates.get(13), 2)),
                    List.of(new DailyWorkout(dates.get(13), 4, 3)));

            assertThat(metrics.values()).hasSize(30);
            assertThat(metrics.values().get(13)).isEqualTo(new DailyMetric(dates.get(13), 2, 4, 3));
            assertThat(metrics.values().getFirst()).isEqualTo(new DailyMetric(dates.getFirst(), 0, 0, 0));
        }
    }

    @Nested
    class 오늘과_최근_7일을_답한다 {

        private final DailyMetrics metrics = DailyMetrics.of(period,
                List.of(new DailySignup(dates.get(22), 5), new DailySignup(dates.get(23), 2),
                        new DailySignup(dates.getLast(), 3)),
                List.of(new DailyWorkout(dates.getLast(), 8, 6)));

        @Test
        void 오늘은_기간의_마지막_날이다() {
            assertThat(metrics.today()).isEqualTo(new DailyMetric(dates.getLast(), 3, 8, 6));
        }

        @Test
        void 최근_7일_가입_수는_오늘을_포함한_7일의_합이다() {
            assertThat(metrics.recentWeekSignupCount()).isEqualTo(5);
        }
    }
}
