package com.fitset.core.ranking.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("랭킹 기간")
class RankingWindowTest {

    // KST 2026-07-03(금) 18:00. 그 주 월요일은 6/29, 그 달 1일은 7/1 이다.
    private static final Instant NOW = Instant.parse("2026-07-03T09:00:00Z");

    @Test
    @DisplayName("보드 갱신 대상에 주간과 월간이 한 번씩 들어간다")
    void rebuildsBothPeriods() {
        assertThat(RankingWindow.allOf(NOW))
                .containsExactlyInAnyOrder(
                        RankingWindow.of(RankingPeriod.WEEKLY, NOW), RankingWindow.of(RankingPeriod.MONTHLY, NOW));
    }

    @Nested
    @DisplayName("기간을 정할 때")
    class Of {

        @Test
        @DisplayName("KST 월요일이자 새해 첫날 자정에 주간과 월간이 동시에 바뀐다")
        void rollsOverBothPeriodsAtNewYear() {
            Instant midnight = Instant.parse("2023-12-31T15:00:00Z");
            for (RankingPeriod period : new RankingPeriod[] {RankingPeriod.WEEKLY, RankingPeriod.MONTHLY}) {
                assertThat(RankingWindow.of(period, midnight.minusNanos(1)).endExclusive())
                        .isEqualTo(midnight);
                assertThat(RankingWindow.of(period, midnight).startInclusive()).isEqualTo(midnight);
            }
        }

        @Test
        @DisplayName("주간은 이번 주 월요일부터 다음 주 월요일 직전까지다")
        void weeklyFromMondayToNextMonday() {
            RankingWindow window = RankingWindow.of(RankingPeriod.WEEKLY, NOW);

            assertThat(window.startInclusive()).isEqualTo(Instant.parse("2026-06-28T15:00:00Z"));
            assertThat(window.endExclusive()).isEqualTo(Instant.parse("2026-07-05T15:00:00Z"));
        }

        @Test
        @DisplayName("월간은 이번 달 1일부터 다음 달 1일 직전까지다")
        void monthlyFromFirstToNextFirst() {
            RankingWindow window = RankingWindow.of(RankingPeriod.MONTHLY, NOW);

            assertThat(window.startInclusive()).isEqualTo(Instant.parse("2026-06-30T15:00:00Z"));
            assertThat(window.endExclusive()).isEqualTo(Instant.parse("2026-07-31T15:00:00Z"));
        }

        @Test
        @DisplayName("UTC 로 전날 밤이어도 KST 로 다음 달이면 그 달을 센다")
        void countsKstMonthWhenUtcPreviousNight() {
            Instant utcJuneKstJuly = Instant.parse("2026-06-30T15:30:00Z");

            RankingWindow window = RankingWindow.of(RankingPeriod.MONTHLY, utcJuneKstJuly);

            assertThat(window.startInclusive()).isEqualTo(Instant.parse("2026-06-30T15:00:00Z"));
        }

        @Test
        @DisplayName("월요일 당일이면 그 날부터 센다")
        void startsFromMondayItself() {
            Instant monday = Instant.parse("2026-06-29T09:00:00Z");

            RankingWindow window = RankingWindow.of(RankingPeriod.WEEKLY, monday);

            assertThat(window.startInclusive()).isEqualTo(Instant.parse("2026-06-28T15:00:00Z"));
        }
    }
}
