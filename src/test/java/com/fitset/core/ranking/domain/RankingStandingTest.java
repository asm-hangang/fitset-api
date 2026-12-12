package com.fitset.core.ranking.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("내 순위")
class RankingStandingTest {

    @Nested
    @DisplayName("앞선 사람 수로 순위를 매길 때")
    class Behind {

        @Test
        @DisplayName("앞선 사람이 없으면 1위다")
        void firstWhenNobodyAhead() {
            assertThat(RankingStanding.behind(0, 500L, 3)).isEqualTo(RankingStanding.ranked(500L, 1, 3));
        }

        @Test
        @DisplayName("앞선 사람 수에 1 을 더한 순위다")
        void rankIsAheadCountPlusOne() {
            assertThat(RankingStanding.behind(4, 500L, 30)).isEqualTo(RankingStanding.ranked(500L, 5, 30));
        }
    }

    @Nested
    @DisplayName("순위순 목록에서 내 순위를 찾을 때")
    class Of {

        private final UUID first = UUID.randomUUID();
        private final UUID second = UUID.randomUUID();
        private final List<RankingEntry> rankedEntries =
                List.of(new RankingEntry(first, 900L), new RankingEntry(second, 500L));

        @Test
        @DisplayName("목록에 있으면 그 자리의 순위와 점수를 돌려준다")
        void returnsRankAndScoreWhenListed() {
            assertThat(RankingStanding.of(rankedEntries, second)).isEqualTo(RankingStanding.ranked(500L, 2, 2));
        }

        @Test
        @DisplayName("목록에 없으면 순위 없이 참가자 수만 돌려준다")
        void unrankedWhenNotListed() {
            assertThat(RankingStanding.of(rankedEntries, UUID.randomUUID())).isEqualTo(RankingStanding.unranked(2));
        }
    }
}
