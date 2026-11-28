package com.fitset.admin.metrics.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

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
            assertThat(period.dates())
                    .hasSize(30)
                    .startsWith(LocalDate.parse("2026-09-02"))
                    .endsWith(LocalDate.parse("2026-10-01"));
            assertThat(period.startInclusive()).isEqualTo(Instant.parse("2026-09-01T15:00:00Z"));
        }
    }

    @Nested
    @DisplayName("일수를 정해 기간을 만들 때")
    class RecentDaysUntilWithDays {

        @Test
        @DisplayName("오늘을 포함해 정한 일수만큼 담고 끝은 내일 KST 자정이다")
        void includesTodayAndEndsAtTomorrowKstMidnight() {
            // given
            Instant now = Instant.parse("2026-10-01T03:00:00Z");

            // when
            MetricsPeriod period = MetricsPeriod.recentDaysUntil(now, 7);

            // then
            assertThat(period.days()).isEqualTo(7);
            assertThat(period.startDate()).isEqualTo(LocalDate.parse("2026-09-25"));
            assertThat(period.endExclusive()).isEqualTo(Instant.parse("2026-10-01T15:00:00Z"));
        }

        @ParameterizedTest
        @ValueSource(ints = {0, 181})
        @DisplayName("1일보다 짧거나 180일보다 길면 INVALID_REQUEST 예외가 발생한다")
        void invalidWhenOutOfRange(int days) {
            assertThatThrownBy(() -> MetricsPeriod.recentDaysUntil(Instant.now(), days))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    @DisplayName("지난 기간을 구할 때")
    class Previous {

        @Test
        @DisplayName("시작일 바로 전날까지 같은 일수만큼 거슬러 간다")
        void sameLengthEndingDayBeforeStart() {
            // given
            MetricsPeriod period = new MetricsPeriod(LocalDate.parse("2026-10-01"), LocalDate.parse("2026-10-07"));

            // when
            MetricsPeriod previous = period.previous();

            // then
            assertThat(previous)
                    .isEqualTo(new MetricsPeriod(LocalDate.parse("2026-09-24"), LocalDate.parse("2026-09-30")));
            assertThat(previous.endExclusive()).isEqualTo(period.startInclusive());
        }
    }

    @Nested
    @DisplayName("시작일과 끝날로 기간을 만들 때")
    class Between {

        @Test
        @DisplayName("끝날을 포함해 KST 자정으로 끊는다")
        void cutsAtKstMidnightIncludingEndDate() {
            // when
            MetricsPeriod period = MetricsPeriod.between(LocalDate.parse("2026-11-01"), LocalDate.parse("2026-11-30"));

            // then
            assertThat(period.startInclusive()).isEqualTo(Instant.parse("2026-10-31T15:00:00Z"));
            assertThat(period.endExclusive()).isEqualTo(Instant.parse("2026-11-30T15:00:00Z"));
        }

        @Test
        @DisplayName("하루짜리 기간도 만든다")
        void allowsSingleDay() {
            // when
            MetricsPeriod period = MetricsPeriod.between(LocalDate.parse("2026-11-12"), LocalDate.parse("2026-11-12"));

            // then
            assertThat(period.days()).isEqualTo(1);
        }

        @Test
        @DisplayName("시작일이 끝날보다 늦으면 INVALID_REQUEST 예외가 발생한다")
        void invalidWhenStartAfterEnd() {
            assertThatThrownBy(
                            () -> MetricsPeriod.between(LocalDate.parse("2026-11-13"), LocalDate.parse("2026-11-12")))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("180일까지는 만들고 181일이면 INVALID_REQUEST 예외가 발생한다")
        void invalidWhenOverOneHundredEightyDays() {
            LocalDate start = LocalDate.parse("2026-01-01");

            assertThat(MetricsPeriod.between(start, start.plusDays(179)).days()).isEqualTo(180);
            assertThatThrownBy(() -> MetricsPeriod.between(start, start.plusDays(180)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
