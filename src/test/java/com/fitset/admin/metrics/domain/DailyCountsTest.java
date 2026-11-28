package com.fitset.admin.metrics.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("일별 수")
class DailyCountsTest {

    private final DailyCounts counts = DailyCounts.of(List.of(
            new DailyCount(LocalDate.parse("2026-09-30"), 4),
            new DailyCount(LocalDate.parse("2026-10-01"), 2),
            new DailyCount(LocalDate.parse("2026-10-03"), 5)));

    @Nested
    @DisplayName("하루의 수를 물을 때")
    class CountOn {

        @Test
        @DisplayName("기록이 없는 날은 0 이다")
        void zeroForMissingDate() {
            assertThat(counts.countOn(LocalDate.parse("2026-10-01"))).isEqualTo(2);
            assertThat(counts.countOn(LocalDate.parse("2026-10-02"))).isZero();
        }
    }

    @Nested
    @DisplayName("기간의 합을 물을 때")
    class SumIn {

        @Test
        @DisplayName("기간 안의 날만 더한다")
        void sumsDatesInPeriodOnly() {
            MetricsPeriod period = new MetricsPeriod(LocalDate.parse("2026-10-01"), LocalDate.parse("2026-10-03"));

            assertThat(counts.sumIn(period)).isEqualTo(7);
            assertThat(counts.sumIn(period.previous())).isEqualTo(4);
        }
    }
}
