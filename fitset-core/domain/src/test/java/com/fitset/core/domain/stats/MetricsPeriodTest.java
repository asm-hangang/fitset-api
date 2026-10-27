package com.fitset.core.domain.stats;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class MetricsPeriodTest {

    @Nested
    class 지표_기간은_KST_오늘까지_30일이다 {

        @Test
        void UTC_로_전날_밤이어도_KST_날짜로_끊는다() {
            // given
            Instant now = Instant.parse("2026-09-30T16:00:00Z");

            // when
            MetricsPeriod period = MetricsPeriod.recentDaysUntil(now);

            // then
            assertThat(period.endDate()).isEqualTo(LocalDate.parse("2026-10-01"));
            assertThat(period.startDate()).isEqualTo(LocalDate.parse("2026-09-02"));
        }

        @Test
        void 시작일_KST_자정부터_오늘까지_하루씩_30개() {
            // given
            MetricsPeriod period = MetricsPeriod.recentDaysUntil(Instant.parse("2026-10-01T03:00:00Z"));

            // when & then
            assertThat(period.dates()).hasSize(30)
                    .startsWith(LocalDate.parse("2026-09-02"))
                    .endsWith(LocalDate.parse("2026-10-01"));
            assertThat(period.startInclusive()).isEqualTo(Instant.parse("2026-09-01T15:00:00Z"));
        }
    }
}
