package com.fitset.core.domain.ranking;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class RankingWindowTest {

    // KST 2026-07-03(금) 18:00. 그 주 월요일은 6/29, 그 달 1일은 7/1 이다.
    private static final Instant NOW = Instant.parse("2026-07-03T09:00:00Z");

    @Nested
    class 기간은_지금_시각에서_KST_로_끊는다 {

        @Test
        void 주간은_이번_주_월요일부터_다음_주_월요일_직전까지() {
            RankingWindow window = RankingWindow.of(RankingPeriod.WEEKLY, NOW);

            assertThat(window.startInclusive()).isEqualTo(Instant.parse("2026-06-28T15:00:00Z"));
            assertThat(window.endExclusive()).isEqualTo(Instant.parse("2026-07-05T15:00:00Z"));
        }

        @Test
        void 월간은_이번_달_1일부터_다음_달_1일_직전까지() {
            RankingWindow window = RankingWindow.of(RankingPeriod.MONTHLY, NOW);

            assertThat(window.startInclusive()).isEqualTo(Instant.parse("2026-06-30T15:00:00Z"));
            assertThat(window.endExclusive()).isEqualTo(Instant.parse("2026-07-31T15:00:00Z"));
        }

        @Test
        void UTC_로_전날_밤이어도_KST_로_다음_달이면_그_달을_센다() {
            Instant utcJuneKstJuly = Instant.parse("2026-06-30T15:30:00Z");

            RankingWindow window = RankingWindow.of(RankingPeriod.MONTHLY, utcJuneKstJuly);

            assertThat(window.startInclusive()).isEqualTo(Instant.parse("2026-06-30T15:00:00Z"));
        }

        @Test
        void 월요일_당일이면_그_날부터_센다() {
            Instant monday = Instant.parse("2026-06-29T09:00:00Z");

            RankingWindow window = RankingWindow.of(RankingPeriod.WEEKLY, monday);

            assertThat(window.startInclusive()).isEqualTo(Instant.parse("2026-06-28T15:00:00Z"));
        }
    }
}
