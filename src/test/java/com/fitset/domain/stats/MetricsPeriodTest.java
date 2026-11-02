package com.fitset.domain.stats;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("지표 기간")
class MetricsPeriodTest {

    @Nested
    @DisplayName("KST 오늘까지 30일 기간을 만들 때")
    class RecentDaysUntil {

        @Test
        @DisplayName("UTC 로 전날 밤이어도 KST 날짜로 끊는다")
        void cutsByKstDateEvenWhenUtcPreviousNight() {
            // given
            Instant now = Instant.parse("2026-09-30T16:00:00Z");

            // when
            MetricsPeriod period = MetricsPeriod.recentDaysUntil(now);

            // then
            assertThat(period.endDate()).isEqualTo(LocalDate.parse("2026-10-01"));
            assertThat(period.startDate()).isEqualTo(LocalDate.parse("2026-09-02"));
        }

        @Test
        @DisplayName("시작일 KST 자정부터 오늘까지 하루씩 30개를 담는다")
        void thirtyDatesFromStartKstMidnightToToday() {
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
